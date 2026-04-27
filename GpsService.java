package com.facetrack.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.LocalDateTime;
import java.util.List;

@Document(collection = "teachers")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Teacher {

    @Id
    private String id;

    @Indexed(unique = true)
    private String employeeCode;

    private String name;

    private String email;

    private String phone;

    private String department;

    private String designation;   // e.g. "Professor", "Assistant Professor"

    private List<String> assignedClasses;  // e.g. ["CS-3A", "CS-3B", "MECH-2A"]

    private List<String> subjects;         // e.g. ["Data Structures", "Algorithms"]

    private String userId;        // linked User.id

    private String avatarInitials;

    private String avatarColor;

    private boolean active;

    private int totalSessionsCreated;

    private LocalDateTime joinedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}