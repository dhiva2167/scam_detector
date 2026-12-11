package com.example.Scam_detector.dto;

import java.util.List;

public record DashboardStatsResponse(
        long totalScanned,
        long totalScams,
        long totalSafe,
        double avgRiskScore,
        List<ScamTypeCount> topScamTypes
) {
    public record ScamTypeCount(String scamType, long count) {}
}