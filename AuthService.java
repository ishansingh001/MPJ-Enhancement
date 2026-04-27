package com.facetrack.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Document(collection = "attendance_records")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceRecord {

    @Id
    private String id;

    private String sessionId;       // linked AttendanceSession.id

    private String studentId;       // linked Student.id

    private String studentName;

    private String rollNumber;

    private String className;

    private String subject;

    private String department;

    private String teacherId;

    private String teacherName;

    private LocalDate date;

    private LocalDateTime markedAt;  // exact time student marked attendance

    private String status;           // PRESENT, LATE, ABSENT

    // GPS verification
    private double studentLat;

    private double studentLng;

    private double distanceFromSession;  // metres from teacher's GPS point

    private boolean gpsValid;           // within allowed radius?

    // Face verification
    private double faceConfidence;      // 0-100 score from recognition

    private boolean faceValid;          // above student's threshold?

    // Overall verification score (weighted)
    private double verificationScore;   // (face * 0.6) + (gps * 0.4)

    private boolean anomalyFlagged;

    private String anomalyReason;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}