package com.example.Scam_detector.dashboard;

import com.example.Scam_detector.dto.AnalysisStatusResponse;
import com.example.Scam_detector.model.ScamVerdict;
import com.example.Scam_detector.model.SuspiciousMessage;
import com.example.Scam_detector.repository.ScamVerdictRepository;
import com.example.Scam_detector.repository.SuspiciousMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.example.Scam_detector.dto.DashboardStatsResponse;
import org.bson.Document;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import java.util.ArrayList;
import java.util.regex.Pattern;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final SuspiciousMessageRepository messageRepository;
    private final ScamVerdictRepository verdictRepository;
    private final MongoTemplate mongoTemplate; 

    public AnalysisStatusResponse getAnalysisStatus(String messageId) {
       
        SuspiciousMessage message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No message found with ID: " + messageId));

       
        ScamVerdict verdict = null;
        if (message.getStatus() == SuspiciousMessage.Status.COMPLETED) {
            verdict = verdictRepository.findByMessageId(messageId).orElse(null);
        }

        return new AnalysisStatusResponse(message.getId(), message.getStatus(), verdict);
    }

    public List<ScamVerdict> getRecentVerdicts() {
        return verdictRepository.findTop20ByOrderByAnalyzedAtDesc();
    }

      public List<ScamVerdict> getViralScams() {
      return verdictRepository.findTop10ByScamTrueOrderByReportCountDesc();
  }

  public DashboardStatsResponse getStats() {
      long total = verdictRepository.count();
      long scams = verdictRepository.countByScamTrue();
      long safe = total - scams;

      Aggregation avgAgg = Aggregation.newAggregation(
              Aggregation.group().avg("riskScore").as("avgRisk"));
      Document avgDoc = mongoTemplate.aggregate(avgAgg, ScamVerdict.class, Document.class)
              .getUniqueMappedResult();
      double avgRisk = 0.0;
      if (avgDoc != null && avgDoc.get("avgRisk") instanceof Number num) {
          avgRisk = Math.round(num.doubleValue() * 100.0) / 100.0;
      }

      Aggregation typeAgg = Aggregation.newAggregation(
              Aggregation.match(Criteria.where("scam").is(true)),
              Aggregation.group("scamType").count().as("count"),
              Aggregation.sort(Sort.Direction.DESC, "count"),
              Aggregation.limit(5),
              Aggregation.project("count").and("_id").as("scamType"));
      List<DashboardStatsResponse.ScamTypeCount> topTypes = mongoTemplate
              .aggregate(typeAgg, ScamVerdict.class, DashboardStatsResponse.ScamTypeCount.class)
              .getMappedResults();

      return new DashboardStatsResponse(total, scams, safe, avgRisk, topTypes);
  }

  public List<ScamVerdict> searchVerdicts(Boolean scam, Integer minRisk, String q) {
      List<Criteria> filters = new ArrayList<>();
      if (scam != null) {
          filters.add(Criteria.where("scam").is(scam));
      }
      if (minRisk != null) {
          filters.add(Criteria.where("riskScore").gte(minRisk));
      }
      if (q != null && !q.isBlank()) {
          String safeRegex = Pattern.quote(q.trim());
          filters.add(new Criteria().orOperator(
                  Criteria.where("scamType").regex(safeRegex, "i"),
                  Criteria.where("explanation").regex(safeRegex, "i")));
      }

      Query query = new Query();
      if (!filters.isEmpty()) {
          query.addCriteria(new Criteria().andOperator(filters));
      }
      query.with(Sort.by(Sort.Direction.DESC, "analyzedAt")).limit(50);
      return mongoTemplate.find(query, ScamVerdict.class);
  }
}