package com.facetrack.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;

@Document(collection = "anomaly_alerts")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnomalyAlert {

    @Id
    private String id;

    private String studentId;

    private String studentName;

    private String rollNumber;

    private String className;

    private String sessionId;

    private String type;        // LOCATION_MISMATCH, FACE_MISMATCH, LATE_PATTERN, PROXY_ATTEMPT

    private String severity;    // LOW, MEDIUM, HIGH

    private String message;

    private double faceConfidence;

    private double gpsDistance;

    private boolean resolved;

    private String resolvedBy;  // admin or teacher name who resolved it

    private String resolvedNote;

    private LocalDateTime triggeredAt;

    private LocalDateTime resolvedAt;
}