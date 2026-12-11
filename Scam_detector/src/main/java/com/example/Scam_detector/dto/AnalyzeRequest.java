package com.example.Scam_detector.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyzeRequest {

    @NotBlank(message = "Content cannot be empty")
    @Size(max = 5000, message = "Message must be under 5000 characters")
    private String content;

    private String sourceType;
}