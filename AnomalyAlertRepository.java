package com.facetrack.controller;

import com.facetrack.repository.*;
import com.facetrack.service.AttendanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class ApiController {

    @Autowired private UserRepository userRepo;
    @Autowired private StudentRepository studentRepo;
    @Autowired private TeacherRepository teacherRepo;
    @Autowired private AttendanceRepository attendanceRepo;
    @Autowired private AttendanceSessionRepository sessionRepo;
    @Autowired private AnomalyAlertRepository alertRepo;
    @Autowired private AttendanceService attendanceService;

    // ── HEALTH CHECK ─────────────────────────────────────────────────

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("status", "UP");
        response.put("timestamp", java.time.LocalDateTime.now());
        response.put("students",  studentRepo.count());
        response.put("teachers",  teacherRepo.count());
        response.put("sessions",  sessionRepo.count());
        response.put("records",   attendanceRepo.count());
        return ResponseEntity.ok(response);
    }

    // ── EXPIRE SESSIONS ──────────────────────────────────────────────

    @PostMapping("/sessions/expire")
    public ResponseEntity<Map<String, Object>> expireSessions() {
        Map<String, Object> response = new HashMap<>();
        attendanceService.expireOldSessions();
        response.put("success", true);
        response.put("message", "Expired sessions updated");
        return ResponseEntity.ok(response);
    }

    // ── CLASSES LIST ─────────────────────────────────────────────────

    @GetMapping("/classes")
    public ResponseEntity<List<String>> getClasses() {
        List<String> classes = studentRepo.findAll()
            .stream()
            .map(s -> s.getClassName())
            .distinct()
            .sorted()
            .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(classes);
    }

    // ── DEPARTMENTS LIST ─────────────────────────────────────────────

    @GetMapping("/departments")
    public ResponseEntity<List<String>> getDepartments() {
        List<String> departments = studentRepo.findAll()
            .stream()
            .map(s -> s.getDepartment())
            .distinct()
            .sorted()
            .collect(java.util.stream.Collectors.toList());
        return ResponseEntity.ok(departments);
    }

    // ── GLOBAL STATS ─────────────────────────────────────────────────

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalStudents",   studentRepo.count());
        stats.put("totalTeachers",   teacherRepo.count());
        stats.put("totalSessions",   sessionRepo.count());
        stats.put("totalRecords",    attendanceRepo.count());
        stats.put("activeSessions",  sessionRepo.findByStatus("ACTIVE").size());
        stats.put("openAlerts",      alertRepo.countByResolved(false));
        return ResponseEntity.ok(stats);
    }
}