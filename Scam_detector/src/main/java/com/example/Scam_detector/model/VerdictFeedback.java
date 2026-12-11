package com.example.Scam_detector.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "verdict_feedback")
public class VerdictFeedback {

    @Id
    private String id;

    @Indexed
    private String messageId;

    private boolean aiPredictedScam;
    private boolean userConfirmedScam;
    private boolean accurate;
    private String comment;

    @Builder.Default
    private Instant submittedAt = Instant.now();
}