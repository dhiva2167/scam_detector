package com.example.Scam_detector.repository;

import com.example.Scam_detector.model.VerdictFeedback;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VerdictFeedbackRepository extends MongoRepository<VerdictFeedback, String> {

    long countByAccurateTrue();

    long countByAiPredictedScamTrueAndUserConfirmedScamFalse();

    long countByAiPredictedScamFalseAndUserConfirmedScamTrue();

    List<VerdictFeedback> findByMessageIdOrderBySubmittedAtDesc(String messageId);
}