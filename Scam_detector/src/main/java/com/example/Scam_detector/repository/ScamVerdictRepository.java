package com.example.Scam_detector.repository;

import com.example.Scam_detector.model.ScamVerdict;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ScamVerdictRepository extends MongoRepository<ScamVerdict, String> {
    
     boolean existsByMessageId(String messageId);

     long countByScamTrue();

     Optional<ScamVerdict> findByMessageId(String messageId);

     List<ScamVerdict> findTop20ByOrderByAnalyzedAtDesc();

     Optional<ScamVerdict> findFirstByContentHashOrderByAnalyzedAtDesc(String contentHash);

     List<ScamVerdict> findTop10ByScamTrueOrderByReportCountDesc();

}