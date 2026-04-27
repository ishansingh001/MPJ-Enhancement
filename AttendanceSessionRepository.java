package com.facetrack.controller;

import com.facetrack.model.*;
import com.facetrack.repository.StudentRepository;
import com.facetrack.service.AttendanceService;
import com.facetrack.service.FaceRecognitionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    @Autowired private AttendanceService      attendanceService;
    @Autowired private StudentRepository      studentRepo;
    @Autowired private FaceRecognitionService faceRecognitionService;

    // AdminController no longer needed — face work happens in the browser.

    // ── PROFILE ──────────────────────────────────────────────────────

    @GetMapping("/profile/{studentId}")
    public ResponseEntity<Student> getProfile(@PathVariable String studentId) {
        return studentRepo.findById(studentId)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    // ── ACTIVE SESSIONS ──────────────────────────────────────────────

    @GetMapping("/sessions/active/{className}")
    public ResponseEntity<List<AttendanceSession>> getActiveSessions(
            @PathVariable String className) {
        return ResponseEntity.ok(
            attendanceService.getClassActiveSessions(className));
    }

    // ── FACE VERIFY + MARK ATTENDANCE ────────────────────────────────
    // Frontend now sends a 128-dim face descriptor (from face-api.js)
    // instead of a raw base64 image. No backend OpenCV needed.
    //
    // Request body: {
    //   sessionId, studentId, latitude, longitude,
    //   descriptor: [128 floats]   ← from face-api.js in the browser
    // }

    @PostMapping("/attendance/verify-and-mark")
    public ResponseEntity<Map<String, Object>> verifyAndMark(
            @RequestBody Map<String, Object> data) {

        Map<String, Object> response = new HashMap<>();
        try {
            String sessionId = (String) data.get("sessionId");
            String studentId = (String) data.get("studentId");
            double latitude  = ((Number) data.get("latitude")).doubleValue();
            double longitude = ((Number) data.get("longitude")).doubleValue();

            @SuppressWarnings("unchecked")
            List<Double> liveDescriptor = (List<Double>) data.get("descriptor");

            // ── Step 1: check descriptor is present ──────────────────
            if (liveDescriptor == null || liveDescriptor.isEmpty()) {
                response.put("success",   false);
                response.put("faceFound", false);
                response.put("message",   "No face detected — look directly at camera");
                return ResponseEntity.ok(response);
            }

            // ── Step 2: load student + stored embedding ───────────────
            Student student = studentRepo.findById(studentId).orElse(null);
            if (student == null) {
                response.put("success", false);
                response.put("message", "Student not found");
                return ResponseEntity.ok(response);
            }
            if (!student.isFaceRegistered() || student.getFaceEmbedding() == null) {
                response.put("success", false);
                response.put("message", "Face not registered — contact admin");
                return ResponseEntity.ok(response);
            }

            // ── Step 3: normalize + compare ──────────────────────────
            List<Double> liveNorm   = faceRecognitionService.normalize(liveDescriptor);
            List<Double> storedNorm = faceRecognitionService.normalize(
                    student.getFaceEmbedding());

            boolean matched    = faceRecognitionService.isMatch(liveNorm, storedNorm);
            double  cosine     = faceRecognitionService.cosineSimilarity(liveNorm, storedNorm);
            double  score      = faceRecognitionService.toConfidenceScore(cosine); // 0–100

            if (!matched) {
                response.put("success",    false);
                response.put("matched",    false);
                response.put("faceFound",  true);
                response.put("confidence", Math.round(score * 100.0) / 100.0);
                response.put("message",    "Face verification failed — are you the right person?");
                return ResponseEntity.ok(response);
            }

            // ── Step 4: mark attendance ───────────────────────────────
            Map<String, Object> result = attendanceService.markAttendance(
                    sessionId, studentId, latitude, longitude, score);

            result.put("faceMatched", true);
            result.put("confidence",  Math.round(score * 100.0) / 100.0);
            result.put("message",     "Face verified ✅ — " + result.get("message"));
            return ResponseEntity.ok(result);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // ── SIMPLE MARK (no face, GPS only) — kept for backward compat ───
    @PostMapping("/attendance/mark")
    public ResponseEntity<Map<String, Object>> markAttendance(
            @RequestBody Map<String, Object> data) {
        Map<String, Object> response = new HashMap<>();
        try {
            Map<String, Object> result = attendanceService.markAttendance(
                (String)  data.get("sessionId"),
                (String)  data.get("studentId"),
                ((Number) data.get("latitude")).doubleValue(),
                ((Number) data.get("longitude")).doubleValue(),
                ((Number) data.get("faceConfidence")).doubleValue()
            );
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to mark attendance: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // ── HISTORY ──────────────────────────────────────────────────────

    @GetMapping("/attendance/history/{studentId}")
    public ResponseEntity<List<AttendanceRecord>> getHistory(
            @PathVariable String studentId) {
        return ResponseEntity.ok(attendanceService.getStudentHistory(studentId));
    }

    @GetMapping("/attendance/stats/{studentId}")
    public ResponseEntity<Map<String, Object>> getStats(
            @PathVariable String studentId) {
        return ResponseEntity.ok(attendanceService.getStudentStats(studentId));
    }

    // ── CHECK ALREADY MARKED ─────────────────────────────────────────

    @GetMapping("/attendance/check/{sessionId}/{studentId}")
    public ResponseEntity<Map<String, Object>> checkMarked(
            @PathVariable String sessionId,
            @PathVariable String studentId) {
        Map<String, Object> response = new HashMap<>();
        boolean marked = attendanceService.getSessionRecords(sessionId)
            .stream()
            .anyMatch(r -> r.getStudentId().equals(studentId));
        response.put("marked", marked);
        return ResponseEntity.ok(response);
    }
}