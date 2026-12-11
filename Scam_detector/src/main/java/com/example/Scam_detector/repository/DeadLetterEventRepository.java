package com.example.Scam_detector.repository;

import com.example.Scam_detector.model.DeadLetterEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeadLetterEventRepository extends MongoRepository<DeadLetterEvent, String> {

    List<DeadLetterEvent> findAllByOrderByFailedAtDesc();

    Optional<DeadLetterEvent> findFirstByMessageIdAndReplayedFalseOrderByFailedAtDesc(String messageId);
}