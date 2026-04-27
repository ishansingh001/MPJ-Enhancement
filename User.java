package com.facetrack.controller;

import com.facetrack.model.*;
import com.facetrack.service.*;
import com.facetrack.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * AdminController — face recognition via face-api.js embeddings.
 *
 * Face detection and embedding extraction happen entirely in the browser
 * using face-api.js (loaded from CDN). This backend only:
 *   1. Stores 128-dim face descriptors (as List<Double>)
 *   2. Compares descriptors via cosine similarity
 *
 * Zero model downloads. Zero native libs. Zero JavaCV.
 *
 * Cosine similarity threshold: > 0.80 = same person
 * (face-api.js descriptors are L2-normalised, so cosine ≈ 1 - euclidean²/2)
 */
@RestController
public class AdminController {

    private static final double COSINE_THRESHOLD = 0.80;

    @Autowired private AdminService adminService;
    @Autowired private AttendanceService attendanceService;
    @Autowired private FaceRecognitionService faceRecognitionService;
    @Autowired private StudentRepository studentRepo;

    // ── COMPAT STUBS for StudentController ───────────────────────────
    // Detection and embedding now happen in the browser via face-api.js.
    // These stubs keep StudentController compiling without changes.
    // StudentController should be updated to use /api/face/recognize instead.

    /** @deprecated Face detection now runs in the browser. Always returns 1. */
    public int detectFaceCount(String base64) {
        return 1; // browser handles detection; assume face present if called
    }

    /** @deprecated Embeddings now come from the browser. Returns empty list. */
    public List<Double> extractEmbedding(String base64) {
        return Collections.emptyList();
    }

    // ── STATUS ────────────────────────────────────────────────────────

    @GetMapping("/api/face/status")
    public ResponseEntity<Map<String, Object>> modelStatus() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("detectorReady",   true);
        r.put("recognizerReady", true);
        r.put("allReady",        true);
        r.put("engine",          "face-api.js (browser-side, no backend models needed)");
        return ResponseEntity.ok(r);
    }

    // ── FACE DETECT ───────────────────────────────────────────────────
    // Detection is now done in the browser. This endpoint is a no-op kept
    // for frontend compatibility — it always reports the detector as ready.

    @PostMapping("/api/face/detect")
    public ResponseEntity<Map<String, Object>> detectFace(
            @RequestBody Map<String, Object> body) {
        Map<String, Object> r = new HashMap<>();
        // Frontend sends { count: N } after running face-api.js locally
        Object count = body.getOrDefault("count", 1);
        r.put("count",         count);
        r.put("detectorReady", true);
        r.put("message",       "Detection handled client-side");
        return ResponseEntity.ok(r);
    }

    // ── FACE ENROLL ───────────────────────────────────────────────────
    // Frontend sends { descriptors: [[...128 floats...], [...], ...] }
    // We average them and store the result as the student's embedding.

    @PostMapping("/api/face/enroll/{studentId}")
    public ResponseEntity<Map<String, Object>> enrollFace(
            @PathVariable String studentId,
            @RequestBody Map<String, Object> body) {

        Map<String, Object> response = new HashMap<>();

        @SuppressWarnings("unchecked")
        List<List<Double>> descriptors = (List<List<Double>>) body.get("descriptors");

        if (descriptors == null || descriptors.isEmpty()) {
            response.put("success", false);
            response.put("message", "No face descriptors received from browser");
            return ResponseEntity.badRequest().body(response);
        }

        final int MIN_SAMPLES = 3;
        if (descriptors.size() < MIN_SAMPLES) {
            response.put("success", false);
            response.put("message", "Need ≥ " + MIN_SAMPLES + " frames, got " + descriptors.size());
            return ResponseEntity.badRequest().body(response);
        }

        List<Double> avgEmbedding = averageEmbeddings(descriptors);
        List<Double> normalized   = faceRecognitionService.normalize(avgEmbedding);

        adminService.registerFace(studentId, normalized);

        System.out.println("✅ Enrolled: " + studentId
                + " | " + descriptors.size() + " samples"
                + " | " + normalized.size() + " dims");

        response.put("success",      true);
        response.put("samplesUsed",  descriptors.size());
        response.put("embeddingDims", normalized.size());
        response.put("message",      "Face enrolled successfully!");
        return ResponseEntity.ok(response);
    }

    // ── FACE RECOGNIZE ────────────────────────────────────────────────
    // Frontend sends { descriptor: [...128 floats...] }

    @PostMapping("/api/face/recognize/{studentId}")
    public ResponseEntity<Map<String, Object>> recognizeFace(
            @PathVariable String studentId,
            @RequestBody Map<String, Object> body) {

        Map<String, Object> response = new HashMap<>();
        try {
            Student student = studentRepo.findById(studentId).orElse(null);
            if (student == null || !student.isFaceRegistered()
                    || student.getFaceEmbedding() == null) {
                response.put("success", false);
                response.put("matched", false);
                response.put("message", "No face registered for this student");
                return ResponseEntity.ok(response);
            }

            @SuppressWarnings("unchecked")
            List<Double> liveDescriptor = (List<Double>) body.get("descriptor");
            if (liveDescriptor == null || liveDescriptor.isEmpty()) {
                response.put("success", false);
                response.put("matched", false);
                response.put("message", "No face descriptor received");
                return ResponseEntity.ok(response);
            }

            List<Double> live   = faceRecognitionService.normalize(liveDescriptor);
            List<Double> stored = faceRecognitionService.normalize(student.getFaceEmbedding());

            double cosine     = cosineSimilarity(live, stored);
            boolean matched   = cosine >= COSINE_THRESHOLD;
            double confidence = Math.min(100.0, (cosine / COSINE_THRESHOLD) * 100.0);

            response.put("success",     true);
            response.put("matched",     matched);
            response.put("confidence",  Math.round(confidence * 100.0) / 100.0);
            response.put("cosineScore", Math.round(cosine    * 10000.0) / 10000.0);
            response.put("threshold",   COSINE_THRESHOLD);
            response.put("message",     matched ? "Face verified ✅" : "Face not matched ❌");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            System.err.println("Recognition error: " + e.getMessage());
            e.printStackTrace();
            response.put("success", false);
            response.put("matched", false);
            response.put("message", "Error: " + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    // ── HELPERS ───────────────────────────────────────────────────────

    private List<Double> averageEmbeddings(List<List<Double>> all) {
        int dims = all.get(0).size();
        double[] avg = new double[dims];
        for (List<Double> emb : all)
            for (int i = 0; i < dims; i++) avg[i] += emb.get(i);
        List<Double> out = new ArrayList<>(dims);
        for (double v : avg) out.add(v / all.size());
        return out;
    }

    private double cosineSimilarity(List<Double> a, List<Double> b) {
        double dot = 0, normA = 0, normB = 0;
        for (int i = 0; i < a.size(); i++) {
            dot   += a.get(i) * b.get(i);
            normA += a.get(i) * a.get(i);
            normB += b.get(i) * b.get(i);
        }
        return (normA == 0 || normB == 0) ? 0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    // ── DASHBOARD ─────────────────────────────────────────────────────

    @GetMapping("/api/admin/dashboard")
    public ResponseEntity<Map<String, Object>> getDashboard() {
        return ResponseEntity.ok(adminService.getDashboardStats());
    }

    // ── STUDENT MANAGEMENT ───────────────────────────────────────────

    @GetMapping("/api/admin/students")
    public ResponseEntity<List<Student>> getAllStudents() {
        return ResponseEntity.ok(adminService.getAllStudents());
    }

    @PostMapping("/api/admin/students")
    public ResponseEntity<Map<String, Object>> addStudent(@RequestBody Map<String, String> data) {
        Map<String, Object> r = new HashMap<>();
        try { r.put("success", true); r.put("student", adminService.addStudent(data)); r.put("message", "Student added"); return ResponseEntity.ok(r); }
        catch (Exception e) { r.put("success", false); r.put("message", e.getMessage()); return ResponseEntity.status(500).body(r); }
    }

    @PutMapping("/api/admin/students/{id}")
    public ResponseEntity<Map<String, Object>> updateStudent(@PathVariable String id, @RequestBody Map<String, String> data) {
        Map<String, Object> r = new HashMap<>();
        try { r.put("success", true); r.put("student", adminService.updateStudent(id, data)); r.put("message", "Updated"); return ResponseEntity.ok(r); }
        catch (Exception e) { r.put("success", false); r.put("message", e.getMessage()); return ResponseEntity.status(500).body(r); }
    }

    @DeleteMapping("/api/admin/students/{id}")
    public ResponseEntity<Map<String, Object>> removeStudent(@PathVariable String id) {
        Map<String, Object> r = new HashMap<>();
        try { adminService.removeStudent(id); r.put("success", true); r.put("message", "Removed"); return ResponseEntity.ok(r); }
        catch (Exception e) { r.put("success", false); r.put("message", e.getMessage()); return ResponseEntity.status(500).body(r); }
    }

    @DeleteMapping("/api/admin/students/{id}/face")
    public ResponseEntity<Map<String, Object>> removeFace(@PathVariable String id) {
        Map<String, Object> r = new HashMap<>();
        try { adminService.removeFace(id); r.put("success", true); r.put("message", "Face removed"); return ResponseEntity.ok(r); }
        catch (Exception e) { r.put("success", false); r.put("message", e.getMessage()); return ResponseEntity.status(500).body(r); }
    }

    // ── TEACHER MANAGEMENT ───────────────────────────────────────────

    @GetMapping("/api/admin/teachers")
    public ResponseEntity<List<Teacher>> getAllTeachers() {
        return ResponseEntity.ok(adminService.getAllTeachers());
    }

    @PostMapping("/api/admin/teachers")
    public ResponseEntity<Map<String, Object>> addTeacher(@RequestBody Map<String, String> data) {
        Map<String, Object> r = new HashMap<>();
        try { r.put("success", true); r.put("teacher", adminService.addTeacher(data)); r.put("message", "Added"); return ResponseEntity.ok(r); }
        catch (Exception e) { r.put("success", false); r.put("message", e.getMessage()); return ResponseEntity.status(500).body(r); }
    }

    @PutMapping("/api/admin/teachers/{id}")
    public ResponseEntity<Map<String, Object>> updateTeacher(@PathVariable String id, @RequestBody Map<String, String> data) {
        Map<String, Object> r = new HashMap<>();
        try { r.put("success", true); r.put("teacher", adminService.updateTeacher(id, data)); r.put("message", "Updated"); return ResponseEntity.ok(r); }
        catch (Exception e) { r.put("success", false); r.put("message", e.getMessage()); return ResponseEntity.status(500).body(r); }
    }

    @DeleteMapping("/api/admin/teachers/{id}")
    public ResponseEntity<Map<String, Object>> removeTeacher(@PathVariable String id) {
        Map<String, Object> r = new HashMap<>();
        try { adminService.removeTeacher(id); r.put("success", true); r.put("message", "Removed"); return ResponseEntity.ok(r); }
        catch (Exception e) { r.put("success", false); r.put("message", e.getMessage()); return ResponseEntity.status(500).body(r); }
    }

    // ── ALERTS ───────────────────────────────────────────────────────

    @GetMapping("/api/admin/alerts")
    public ResponseEntity<List<AnomalyAlert>> getAlerts(@RequestParam(defaultValue = "false") boolean all) {
        return ResponseEntity.ok(all ? adminService.getAllAlerts() : adminService.getUnresolvedAlerts());
    }

    @PutMapping("/api/admin/alerts/{id}/resolve")
    public ResponseEntity<Map<String, Object>> resolveAlert(@PathVariable String id, @RequestBody Map<String, String> data) {
        Map<String, Object> r = new HashMap<>();
        try { r.put("success", true); r.put("alert", adminService.resolveAlert(id, data.get("resolvedBy"), data.get("note"))); r.put("message", "Resolved"); return ResponseEntity.ok(r); }
        catch (Exception e) { r.put("success", false); r.put("message", e.getMessage()); return ResponseEntity.status(500).body(r); }
    }

    // ── USERS / SESSIONS ──────────────────────────────────────────────

    @GetMapping("/api/admin/users")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @GetMapping("/api/admin/sessions")
    public ResponseEntity<List<AttendanceSession>> getAllSessions() {
        return ResponseEntity.ok(attendanceService.getActiveSessions());
    }

    @GetMapping("/api/admin/attendance/class/{className}")
    public ResponseEntity<List<AttendanceRecord>> getClassAttendance(@PathVariable String className) {
        return ResponseEntity.ok(attendanceService.getClassAttendance(className));
    }
}