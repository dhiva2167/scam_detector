package com.example.Scam_detector.ops;

import com.example.Scam_detector.dto.AnalyzeResponse;
import com.example.Scam_detector.model.DeadLetterEvent;
import com.example.Scam_detector.model.SuspiciousMessage;
import com.example.Scam_detector.repository.DeadLetterEventRepository;
import com.example.Scam_detector.repository.SuspiciousMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class OpsService {

    private final DeadLetterEventRepository deadLetterRepository;
    private final SuspiciousMessageRepository messageRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public List<DeadLetterEvent> listDeadLetters() {
        return deadLetterRepository.findAllByOrderByFailedAtDesc();
    }

    public AnalyzeResponse replayMessage(String messageId) {
        SuspiciousMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Message not found: " + messageId));

        message.setStatus(SuspiciousMessage.Status.PENDING);
        messageRepository.save(message);

        try {

            kafkaTemplate.send("suspicious-messages", messageId).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            message.setStatus(SuspiciousMessage.Status.FAILED);
            messageRepository.save(message);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Kafka replay failed: " + e.getMessage());
        }

        deadLetterRepository.findFirstByMessageIdAndReplayedFalseOrderByFailedAtDesc(messageId)
                .ifPresent(dlt -> {
                    dlt.setReplayed(true);
                    dlt.setReplayedAt(Instant.now());
                    deadLetterRepository.save(dlt);
                });

        return new AnalyzeResponse(messageId, SuspiciousMessage.Status.PENDING);
    }
}