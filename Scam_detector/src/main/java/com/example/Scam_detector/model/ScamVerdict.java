package com.example.Scam_detector.model;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.util.List;
import java.time.Instant;
import org.springframework.data.mongodb.core.index.Indexed;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "scam_verdict")
public class ScamVerdict {
    
   
    @Id
    private String id;
    @Indexed(unique = true)
    private String messageId;
    private boolean scam;
    private int riskScore;
    private String scamType;
    private boolean threatDbMatch;
    private String explanation;
    private List<String> redFlags;
    private String actionAdvice;
    @Indexed
    private String contentHash;

    @Builder.Default
    private long reportCount = 1L;
    @Builder.Default
    private Instant analyzedAt = Instant.now();

}