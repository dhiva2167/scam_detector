package com.example.Scam_detector.feedback;

import com.example.Scam_detector.dto.FeedbackAccuracyResponse;
import com.example.Scam_detector.dto.FeedbackRequest;
import com.example.Scam_detector.model.VerdictFeedback;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping("/{messageId}")
    public ResponseEntity<VerdictFeedback> submitFeedback(
            @PathVariable String messageId,
            @Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feedbackService.submitFeedback(messageId, request));
    }

    @GetMapping("/accuracy")
    public FeedbackAccuracyResponse getAccuracy() {
        return feedbackService.getAccuracyMetrics();
    }

    @GetMapping("/{messageId}")
    public List<VerdictFeedback> getMessageFeedback(@PathVariable String messageId) {
        return feedbackService.getFeedbackForMessage(messageId);
    }
}