package com.justiceassist.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reports")
public class Report {

    public enum Status {
        PENDING,
        PROCESSING,
        ANALYZED,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "original_filename")
    private String originalFilename;

    @Column(name = "file_path")
    private String filePath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @Column(name = "extracted_text", columnDefinition = "TEXT")
    private String extractedText;

    @Column(name = "forensic_summary", columnDefinition = "TEXT")
    private String forensicSummary;

    @Column(name = "forensic_details", columnDefinition = "TEXT")
    private String forensicDetails;

    @Column(name = "metadata_info", columnDefinition = "TEXT")
    private String metadataInfo;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "analyzed_at")
    private LocalDateTime analyzedAt;

    public Report() {
        this.status = Status.PENDING;
    }

    public Report(Long userId, String originalFilename, String filePath) {
        this.userId = userId;
        this.originalFilename = originalFilename;
        this.filePath = filePath;
        this.status = Status.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public void setOriginalFilename(String originalFilename) {
        this.originalFilename = originalFilename;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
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
