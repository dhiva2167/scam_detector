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
@Document(collection = "threat_domains")
public class ThreatDomain {

    @Id
    private String id;

    @Indexed(unique = true)
    private String domain;

    private String category;

    @Builder.Default
    private Instant addedAt = Instant.now();
}