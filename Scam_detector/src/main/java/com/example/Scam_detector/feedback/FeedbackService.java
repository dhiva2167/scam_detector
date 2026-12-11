package com.example.Scam_detector.feedback;

import com.example.Scam_detector.dto.FeedbackAccuracyResponse;
import com.example.Scam_detector.dto.FeedbackRequest;
import com.example.Scam_detector.model.ScamVerdict;
import com.example.Scam_detector.model.VerdictFeedback;
import com.example.Scam_detector.repository.ScamVerdictRepository;
import com.example.Scam_detector.repository.VerdictFeedbackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FeedbackService {

    private final VerdictFeedbackRepository feedbackRepository;
    private final ScamVerdictRepository verdictRepository;

    public VerdictFeedback submitFeedback(String messageId, FeedbackRequest request) {
        ScamVerdict verdict = verdictRepository.findByMessageId(messageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No completed verdict found for messageId: " + messageId));

        boolean aiPredicted = verdict.isScam();
        boolean userConfirmed = request.actualScam();

        VerdictFeedback feedback = VerdictFeedback.builder()
                .messageId(messageId)
                .aiPredictedScam(aiPredicted)
                .userConfirmedScam(userConfirmed)
                .accurate(aiPredicted == userConfirmed)
                .comment(request.comment() != null ? request.comment().trim() : null)
                .build();

        return feedbackRepository.save(feedback);
    }

    public List<VerdictFeedback> getFeedbackForMessage(String messageId) {
        return feedbackRepository.findByMessageIdOrderBySubmittedAtDesc(messageId);
    }

    public FeedbackAccuracyResponse getAccuracyMetrics() {
        long total = feedbackRepository.count();
        long accurate = feedbackRepository.countByAccurateTrue();
        long falsePositives = feedbackRepository.countByAiPredictedScamTrueAndUserConfirmedScamFalse();
        long falseNegatives = feedbackRepository.countByAiPredictedScamFalseAndUserConfirmedScamTrue();
        double accuracyPercent = total == 0 ? 100.0 : Math.round((accurate * 10000.0) / total) / 100.0;

        return new FeedbackAccuracyResponse(total, accurate, falsePositives, falseNegatives, accuracyPercent);
    }
}