package com.example.Scam_detector.ingestion;

import com.example.Scam_detector.dto.AnalyzeRequest;
import com.example.Scam_detector.model.SuspiciousMessage;
import com.example.Scam_detector.repository.SuspiciousMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.concurrent.TimeUnit;
import com.example.Scam_detector.dto.AnalyzeResponse;
import com.example.Scam_detector.model.ScamVerdict;
import com.example.Scam_detector.repository.ScamVerdictRepository;
import com.example.Scam_detector.util.HashUtil;
import java.util.Optional;
import com.example.Scam_detector.dto.BatchAnalyzeRequest;
import java.util.List;

@Service 
@RequiredArgsConstructor
public class IngestionService {

    private final SuspiciousMessageRepository repository; 
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ScamVerdictRepository verdictRepository;
    public AnalyzeResponse processMessage(AnalyzeRequest request) {
        
          String hash = HashUtil.sha256Normalized(request.getContent());

   
    Optional<ScamVerdict> cached = verdictRepository.findFirstByContentHashOrderByAnalyzedAtDesc(hash);
    if (cached.isPresent()) {
        ScamVerdict existing = cached.get();
        existing.setReportCount(existing.getReportCount() + 1);
        verdictRepository.save(existing);
        return new AnalyzeResponse(existing.getMessageId(), SuspiciousMessage.Status.COMPLETED);
    }

      String sourceType = (request.getSourceType() != null && !request.getSourceType().isBlank())
        ? request.getSourceType().trim()
        : "unknown";

        SuspiciousMessage message = SuspiciousMessage.builder()
                .content(request.getContent().trim())
                .sourceType(sourceType)
                .contentHash(hash)
                .status(SuspiciousMessage.Status.PENDING)
                .build();

        SuspiciousMessage savedMessage = repository.save(message);

        
         try {
         kafkaTemplate.send("suspicious-messages", savedMessage.getId()).get(10, TimeUnit.SECONDS);
         } 
         catch (Exception e)
          {
         savedMessage.setStatus(SuspiciousMessage.Status.FAILED);
         repository.save(savedMessage);
         throw new ResponseStatusException(
                 HttpStatus.SERVICE_UNAVAILABLE, "Queue temporarily unavailable, please retry");
           }

      
            return new AnalyzeResponse(savedMessage.getId(), SuspiciousMessage.Status.PENDING);
    }

        public List<AnalyzeResponse> processBatch(BatchAnalyzeRequest request) {
        return request.messages().stream()
                .map(this::processMessage)
                .toList();
    }
}