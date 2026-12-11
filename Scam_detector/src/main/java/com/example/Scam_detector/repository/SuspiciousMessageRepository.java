package com.example.Scam_detector.repository;

import com.example.Scam_detector.model.SuspiciousMessage;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SuspiciousMessageRepository extends MongoRepository<SuspiciousMessage, String> {
    

    
}