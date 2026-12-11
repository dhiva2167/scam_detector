package com.example.Scam_detector.ingestion;

import com.example.Scam_detector.dto.AnalyzeRequest;
import com.example.Scam_detector.dto.AnalyzeResponse;
import com.example.Scam_detector.dto.BatchAnalyzeRequest;
import com.example.Scam_detector.model.SuspiciousMessage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/analyze")
public class IngestionController {

    private final IngestionService ingestionService;

    @PostMapping
    public ResponseEntity<AnalyzeResponse> receiveSuspiciousMessage(
            @Valid @RequestBody AnalyzeRequest request) {
        AnalyzeResponse response = ingestionService.processMessage(request);
        if (response.status() == SuspiciousMessage.Status.COMPLETED) {
            return ResponseEntity.ok(response);
        }
        return ResponseEntity.accepted().body(response);
    }

    @PostMapping("/batch")
    public ResponseEntity<List<AnalyzeResponse>> receiveBatch(
            @Valid @RequestBody BatchAnalyzeRequest request) {
        return ResponseEntity.accepted().body(ingestionService.processBatch(request));
    }
}