package com.facetrack.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;

@Document(collection = "attendance_sessions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSession {

    @Id
    private String id;

    private String teacherId;       // Teacher.id who created the session

    private String teacherName;

    private String className;       // e.g. "CS-3A"

    private String subject;         // e.g. "Data Structures"

    private String department;

    private String status;          // ACTIVE, CLOSED, EXPIRED

    private LocalDateTime startTime;

    private LocalDateTime endTime;  // startTime + durationMinutes

    private int durationMinutes;    // teacher controls this, e.g. 10, 15, 30

    private double latitude;        // teacher's GPS location when creating session

    private double longitude;

    private double allowedRadiusMeters;  // students must be within this radius, default 100m

    private int totalStudents;      // total enrolled in the class

    private int totalMarked;        // how many marked so far

    private boolean faceRequired;   // whether face verification is mandatory

    private String notes;           // optional note from teacher

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}