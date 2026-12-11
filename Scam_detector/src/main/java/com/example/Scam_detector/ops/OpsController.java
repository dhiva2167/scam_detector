package com.example.Scam_detector.ops;

import com.example.Scam_detector.dto.AnalyzeResponse;
import com.example.Scam_detector.model.DeadLetterEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ops")
@RequiredArgsConstructor
public class OpsController {

    private final OpsService opsService;

    @GetMapping("/dlq")
    public List<DeadLetterEvent> getDeadLetterQueue() {
        return opsService.listDeadLetters();
    }

    @PostMapping("/dlq/{messageId}/replay")
    public ResponseEntity<AnalyzeResponse> replayDeadLetter(@PathVariable String messageId) {
        return ResponseEntity.accepted().body(opsService.replayMessage(messageId));
    }
}