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
@Document(collection = "dead_letter_events")
public class DeadLetterEvent {

    @Id
    private String id;

    @Indexed
    private String messageId;

    private String originalTopic;
    private String errorMessage;

    @Builder.Default
    private Instant failedAt = Instant.now();

    @Builder.Default
    private boolean replayed = false;

    private Instant replayedAt;
}