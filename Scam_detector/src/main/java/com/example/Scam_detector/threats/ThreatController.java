package com.example.Scam_detector.threats;

import com.example.Scam_detector.dto.ThreatDomainRequest;
import com.example.Scam_detector.model.ThreatDomain;
import com.example.Scam_detector.repository.ThreatDomainRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/threats/domains")
@RequiredArgsConstructor
public class ThreatController {

    private final ThreatDomainRepository threatDomainRepository;

    @GetMapping
    public List<ThreatDomain> listDomains() {
        return threatDomainRepository.findAllByOrderByAddedAtDesc();
    }

    @PostMapping
    public ResponseEntity<ThreatDomain> addDomain(@Valid @RequestBody ThreatDomainRequest request) {
        String normalized = request.domain().trim().toLowerCase()
                .replaceFirst("^https?://", "")
                .replaceAll("/.*$", "");

        if (threatDomainRepository.existsByDomain(normalized)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Domain already blocklisted: " + normalized);
        }

        ThreatDomain saved = threatDomainRepository.save(ThreatDomain.builder()
                .domain(normalized)
                .category(request.category() != null && !request.category().isBlank()
                        ? request.category().trim() : "phishing")
                .build());
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDomain(@PathVariable String id) {
        if (!threatDomainRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Threat domain not found: " + id);
        }
        threatDomainRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}