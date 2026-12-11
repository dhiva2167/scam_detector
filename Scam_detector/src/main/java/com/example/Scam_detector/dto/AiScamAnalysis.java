package com.example.Scam_detector.dto;


import java.util.List;

public record AiScamAnalysis(
    boolean isScam,
    int riskScore,
    String scamType,
    List<String> redFlags,
    String explanation,
    String actionAdvice
) {}
