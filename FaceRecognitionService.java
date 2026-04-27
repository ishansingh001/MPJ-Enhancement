package com.facetrack.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "students")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Student {

    @Id
    private String id;

    @Indexed(unique = true)
    private String rollNumber;

    private String name;

    private String email;

    private String phone;

    private String department;

    private String year;        // e.g. "1st", "2nd", "3rd", "4th"

    private String className;   // e.g. "CS-3A", "MECH-2B"

    private String userId;      // linked User.id

    private String avatarInitials;

    private String avatarColor;

    private boolean active;

    private boolean faceRegistered;

    private List<Double> faceEmbedding;   // stored face vector for recognition

    private double faceConfidenceThreshold;  // per-student threshold, default 75.0

    private int totalPresent;

    private int totalAbsent;

    private int totalLate;

    private LocalDateTime joinedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}