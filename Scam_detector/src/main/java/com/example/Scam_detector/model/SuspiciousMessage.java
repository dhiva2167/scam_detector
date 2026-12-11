package com.example.Scam_detector.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "suspicious_messages")
public class SuspiciousMessage {
    
    @Id
    private String id;
    private String content;
    private String sourceType;
    private String contentHash;
    @Builder.Default
    private Instant submittedAt = Instant.now();
    @Builder.Default
    private Status status = Status.PENDING;

     public enum Status {
        PENDING,
        ANALYZING,
        RETRYING, 
        COMPLETED,
        FAILED
    }

   
     

}