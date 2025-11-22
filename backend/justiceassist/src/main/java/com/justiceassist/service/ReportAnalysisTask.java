package com.justiceassist.service;

import com.justiceassist.model.Report;
import com.justiceassist.repository.ReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class ReportAnalysisTask {

    private static final Logger logger = LoggerFactory.getLogger(ReportAnalysisTask.class);

    private final ReportRepository reportRepository;
    private final ForensicService forensicService;
    private final AIService aiService;

    public ReportAnalysisTask(ReportRepository reportRepository, ForensicService forensicService, AIService aiService) {
        this.reportRepository = reportRepository;
        this.forensicService = forensicService;
        this.aiService = aiService;
    }

    @Async("taskExecutor")
    public void analyzeReport(Long reportId) {
        logger.info("Starting async analysis for report: {}", reportId);

        Report report = reportRepository.findById(reportId).orElse(null);
        if (report == null) {
            logger.error("Report not found: {}", reportId);
            return;
        }

        try {
            // Update status to PROCESSING
            report.setStatus(Report.Status.PROCESSING);
            reportRepository.save(report);

            // Step 1: Extract text from the document
            String extractedText = forensicService.extractText(report.getFilePath(), report.getOriginalFilename());
            report.setExtractedText(extractedText);
            logger.info("Extracted {} characters from document", extractedText.length());

            // Step 2: Extract metadata
            String metadata = forensicService.extractMetadata(report.getFilePath());
            report.setMetadataInfo(metadata);

            // Step 3: Perform preliminary forensic analysis
            Map<String, Object> forensicAnalysis = forensicService.analyzeContent(extractedText);
            
            // Step 4: Run AI analysis with the agent
            Map<String, String> aiResult = aiService.analyzeReport(extractedText, metadata, forensicAnalysis);

            // Step 5: Update report with results
            report.setForensicSummary(aiResult.get("summary"));
            report.setForensicDetails(aiResult.get("details"));
            report.setStatus(Report.Status.ANALYZED);
            report.setAnalyzedAt(LocalDateTime.now());

            reportRepository.save(report);
            logger.info("Report {} analysis completed successfully", reportId);

        } catch (Exception e) {
            logger.error("Report {} analysis failed: {}", reportId, e.getMessage(), e);
            report.setStatus(Report.Status.FAILED);
            report.setErrorMessage(e.getMessage());
            reportRepository.save(report);
        }
    }
}
