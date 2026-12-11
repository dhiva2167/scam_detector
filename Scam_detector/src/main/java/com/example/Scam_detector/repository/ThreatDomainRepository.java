package com.example.Scam_detector.repository;

import com.example.Scam_detector.model.ThreatDomain;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ThreatDomainRepository extends MongoRepository<ThreatDomain, String> {

    boolean existsByDomain(String domain);

    List<ThreatDomain> findAllByOrderByAddedAtDesc();
}