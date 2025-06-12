package com.justiceassist.dto;

import com.justiceassist.model.Report;
import java.time.LocalDateTime;

public class ReportResponse {

    private Long id;
    private String originalFilename;
    private String status;
    private String forensicSummary;
    private String forensicDetails;
    private String metadataInfo;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime analyzedAt;

    public ReportResponse() {
    }

    public static ReportResponse fromReport(Report report) {
        ReportResponse response = new ReportResponse();
        response.setId(report.getId());
        response.setOriginalFilename(report.getOriginalFilename());
        response.setStatus(report.getStatus().name());
        response.setForensicSummary(report.getForensicSummary());
        response.setForensicDetails(report.getForensicDetails());
        response.setMetadataInfo(report.getMetadataInfo());
        response.setErrorMessage(report.getErrorMessage());
        response.setCreatedAt(report.getCreatedAt());
        response.setAnalyzedAt(report.getAnalyzedAt());
        return response;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getForensicSummary() {
        return forensicSummary;
    }

    public void setForensicSummary(String forensicSummary) {
        this.forensicSummary = forensicSummary;
    }

    public String getForensicDetails() {
        return forensicDetails;
    }

    public void setForensicDetails(String forensicDetails) {
        this.forensicDetails = forensicDetails;
    }

    public String getMetadataInfo() {
        return metadataInfo;
    }

    public void setMetadataInfo(String metadataInfo) {
        this.metadataInfo = metadataInfo;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getAnalyzedAt() {
        return analyzedAt;
    }

    public void setAnalyzedAt(LocalDateTime analyzedAt) {
        this.analyzedAt = analyzedAt;
    }
}
