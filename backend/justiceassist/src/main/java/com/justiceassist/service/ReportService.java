package com.justiceassist.service;

import com.justiceassist.dto.ReportResponse;
import com.justiceassist.exception.ApiException;
import com.justiceassist.model.Report;
import com.justiceassist.repository.ReportRepository;
import com.justiceassist.utils.FileUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final Logger logger = LoggerFactory.getLogger(ReportService.class);

    private final ReportRepository reportRepository;
    private final FileUtil fileUtil;
    private final ReportAnalysisTask reportAnalysisTask;

    public ReportService(ReportRepository reportRepository, FileUtil fileUtil, ReportAnalysisTask reportAnalysisTask) {
        this.reportRepository = reportRepository;
        this.fileUtil = fileUtil;
        this.reportAnalysisTask = reportAnalysisTask;
    }

    public Report submitReport(Long userId, MultipartFile file) {
        logger.info("Submitting report for user {} with file: {}", userId, file.getOriginalFilename());

        try {
            // Save the uploaded file
            String filePath = fileUtil.saveFile(file);
            
            // Create and save the report
            Report report = new Report(userId, file.getOriginalFilename(), filePath);
            report = reportRepository.save(report);
            
            logger.info("Report {} created with status PENDING", report.getId());

            // Trigger async analysis
            reportAnalysisTask.analyzeReport(report.getId());

            return report;
        } catch (IOException e) {
            logger.error("Failed to save uploaded file: {}", e.getMessage());
            throw new ApiException("Failed to save uploaded file", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public List<ReportResponse> getUserReports(Long userId) {
        List<Report> reports = reportRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return reports.stream()
            .map(ReportResponse::fromReport)
            .collect(Collectors.toList());
    }

    public ReportResponse getReport(Long reportId, Long userId) {
        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new ApiException("Report not found", HttpStatus.NOT_FOUND));
        
        // Check if user owns this report (unless admin check happens at controller level)
        if (!report.getUserId().equals(userId)) {
            throw new ApiException("Access denied to this report", HttpStatus.FORBIDDEN);
        }

        return ReportResponse.fromReport(report);
    }

    public ReportResponse getReportAdmin(Long reportId) {
        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new ApiException("Report not found", HttpStatus.NOT_FOUND));
        return ReportResponse.fromReport(report);
    }

    public List<ReportResponse> getAllReports() {
        return reportRepository.findAll().stream()
            .map(ReportResponse::fromReport)
            .collect(Collectors.toList());
    }

    public void deleteReport(Long reportId, Long userId) {
        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new ApiException("Report not found", HttpStatus.NOT_FOUND));
        
        if (!report.getUserId().equals(userId)) {
            throw new ApiException("Access denied to this report", HttpStatus.FORBIDDEN);
        }

        // Delete the file
        try {
            fileUtil.deleteFile(report.getFilePath());
        } catch (IOException e) {
            logger.warn("Failed to delete file: {}", e.getMessage());
        }

        reportRepository.delete(report);
        logger.info("Report {} deleted", reportId);
    }

    public Report updateReportStatus(Long reportId, Report.Status status, String errorMessage) {
        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new ApiException("Report not found", HttpStatus.NOT_FOUND));
        
        report.setStatus(status);
        if (errorMessage != null) {
            report.setErrorMessage(errorMessage);
        }
        
        return reportRepository.save(report);
    }
}
