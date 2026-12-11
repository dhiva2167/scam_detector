package com.example.Scam_detector.dashboard;

import com.example.Scam_detector.dto.AnalysisStatusResponse;
import com.example.Scam_detector.model.ScamVerdict;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import com.example.Scam_detector.dto.DashboardStatsResponse;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;


@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;
    private final AnalysisStreamService streamService;

    // Frontend checks this with the tracking ID:
    // GET http://localhost:8080/api/dashboard/status/{messageId}
    @GetMapping("/status/{messageId}")
    public AnalysisStatusResponse getStatus(@PathVariable String messageId) {
        return dashboardService.getAnalysisStatus(messageId);
    }

    // Public feed of the 20 latest analyzed scams:
    // GET http://localhost:8080/api/dashboard/recent
    @GetMapping("/recent")
    public List<ScamVerdict> getRecentVerdicts() {
        return dashboardService.getRecentVerdicts();
    }

        @GetMapping("/viral")
    public List<ScamVerdict> getViralScams() {
        return dashboardService.getViralScams();
    }

    @GetMapping("/stats")
    public DashboardStatsResponse getStats() {
        return dashboardService.getStats();
    }

    @GetMapping("/search")
    public List<ScamVerdict> searchVerdicts(
            @RequestParam(required = false) Boolean scam,
            @RequestParam(required = false) Integer minRisk,
            @RequestParam(required = false) String q) {
        return dashboardService.searchVerdicts(scam, minRisk, q);
    }

    @GetMapping(value = "/stream/{messageId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamStatus(@PathVariable String messageId) {
      AnalysisStatusResponse current = dashboardService.getAnalysisStatus(messageId);
      return streamService.subscribe(messageId, current);
  }
}