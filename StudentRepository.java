package com.facetrack.controller;

import com.facetrack.model.*;
import com.facetrack.repository.TeacherRepository;
import com.facetrack.service.AttendanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/teacher")
public class TeacherController {

    @Autowired private AttendanceService attendanceService;
    @Autowired private TeacherRepository teacherRepo;

    // ── PROFILE ──────────────────────────────────────────────────────

    @GetMapping("/profile/{teacherId}")
    public ResponseEntity<Teacher> getProfile(@PathVariable String teacherId) {
        return teacherRepo.findById(teacherId)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    // ── SESSION MANAGEMENT ───────────────────────────────────────────

    @PostMapping("/sessions")
    public ResponseEntity<Map<String, Object>> createSession(
            @RequestBody Map<String, Object> data) {
        Map<String, Object> response = new HashMap<>();
        try {
            AttendanceSession session = attendanceService.createSession(
                (String)  data.get("teacherId"),
                (String)  data.get("className"),
                (String)  data.get("subject"),
                (Integer) data.get("durationMinutes"),
                ((Number) data.get("latitude")).doubleValue(),
                ((Number) data.get("longitude")).doubleValue(),
                data.containsKey("allowedRadius")
                    ? ((Number) data.get("allowedRadius")).doubleValue() : 100.0,
                data.containsKey("faceRequired")
                    ? (Boolean) data.get("faceRequired") : true,
                (String)  data.getOrDefault("notes", "")
            );
            response.put("success", true);
            response.put("session", session);
            response.put("message", "Session created successfully");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to create session: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @PutMapping("/sessions/{sessionId}/close")
    public ResponseEntity<Map<String, Object>> closeSession(
            @PathVariable String sessionId) {
        Map<String, Object> response = new HashMap<>();
        try {
            AttendanceSession session = attendanceService.closeSession(sessionId);
            response.put("success", true);
            response.put("session", session);
            response.put("message", "Session closed");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to close session: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @PutMapping("/sessions/{sessionId}/extend")
    public ResponseEntity<Map<String, Object>> extendSession(
            @PathVariable String sessionId,
            @RequestBody Map<String, Integer> data) {
        Map<String, Object> response = new HashMap<>();
        try {
            AttendanceSession session = attendanceService.extendSession(
                sessionId, data.get("extraMinutes"));
            response.put("success", true);
            response.put("session", session);
            response.put("message", "Session extended by " + data.get("extraMinutes") + " minutes");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Failed to extend session: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    @GetMapping("/sessions/{teacherId}")
    public ResponseEntity<List<AttendanceSession>> getMySessions(
            @PathVariable String teacherId) {
        return ResponseEntity.ok(attendanceService.getTeacherSessions(teacherId));
    }

    @GetMapping("/sessions/active")
    public ResponseEntity<List<AttendanceSession>> getActiveSessions() {
        return ResponseEntity.ok(attendanceService.getActiveSessions());
    }

    // ── ATTENDANCE RECORDS ───────────────────────────────────────────

    @GetMapping("/attendance/session/{sessionId}")
    public ResponseEntity<List<AttendanceRecord>> getSessionAttendance(
            @PathVariable String sessionId) {
        return ResponseEntity.ok(attendanceService.getSessionRecords(sessionId));
    }

    @GetMapping("/attendance/class/{className}")
    public ResponseEntity<List<AttendanceRecord>> getClassAttendance(
            @PathVariable String className) {
        return ResponseEntity.ok(attendanceService.getClassAttendance(className));
    }

    @GetMapping("/session/{sessionId}")
    public ResponseEntity<AttendanceSession> getSession(
            @PathVariable String sessionId) {
        AttendanceSession session = attendanceService.getSession(sessionId);
        if (session == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(session);
    }
}