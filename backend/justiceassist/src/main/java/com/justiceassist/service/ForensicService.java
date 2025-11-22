package com.justiceassist.service;

import com.justiceassist.utils.FileUtil;
import com.justiceassist.utils.ForensicTools;
import com.justiceassist.utils.OCRUtil;
import com.justiceassist.utils.PDFUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ForensicService {

    private static final Logger logger = LoggerFactory.getLogger(ForensicService.class);

    private final FileUtil fileUtil;
    private final OCRUtil ocrUtil;
    private final PDFUtil pdfUtil;
    private final ForensicTools forensicTools;
    private final ObjectMapper objectMapper;

    public ForensicService(FileUtil fileUtil, OCRUtil ocrUtil, PDFUtil pdfUtil, ForensicTools forensicTools) {
        this.fileUtil = fileUtil;
        this.ocrUtil = ocrUtil;
        this.pdfUtil = pdfUtil;
        this.forensicTools = forensicTools;
        this.objectMapper = new ObjectMapper();
    }

    public String extractText(String filePath, String originalFilename) {
        logger.info("Extracting text from file: {}", originalFilename);

        if (fileUtil.isPdf(originalFilename)) {
            return pdfUtil.extractTextFromPdf(filePath);
        } else if (fileUtil.isImage(originalFilename)) {
            return ocrUtil.extractTextFromImage(filePath);
        } else {
            logger.warn("Unsupported file type for text extraction: {}", originalFilename);
            return "";
        }
    }

    public String extractMetadata(String filePath) {
        logger.info("Extracting metadata from file: {}", filePath);
        try {
            Map<String, String> metadata = forensicTools.extractImageMetadata(filePath);
            return objectMapper.writeValueAsString(metadata);
        } catch (Exception e) {
            logger.error("Failed to serialize metadata: {}", e.getMessage());
            return "{}";
        }
    }

    public Map<String, Object> analyzeContent(String extractedText) {
        Map<String, Object> analysis = new HashMap<>();

        // Extract IPs and URLs from the text
        List<String> ips = forensicTools.extractIPsFromText(extractedText);
        List<String> urls = forensicTools.extractURLsFromText(extractedText);

        analysis.put("extracted_ips", ips);
        analysis.put("extracted_urls", urls);
        analysis.put("ip_count", ips.size());
        analysis.put("url_count", urls.size());

        logger.info("Found {} IPs and {} URLs in content", ips.size(), urls.size());

        // Perform IP lookups (limited to first 5 for performance)
        if (!ips.isEmpty()) {
            int limit = Math.min(ips.size(), 5);
            List<Map<String, Object>> ipInfo = forensicTools.lookupMultipleIPs(ips.subList(0, limit));
            analysis.put("ip_analysis", ipInfo);
        }

        // Perform URL inspections (limited to first 5 for performance)
        if (!urls.isEmpty()) {
            int limit = Math.min(urls.size(), 5);
            List<Map<String, Object>> urlInfo = forensicTools.inspectMultipleURLs(urls.subList(0, limit));
            analysis.put("url_analysis", urlInfo);
        }

        return analysis;
    }

    public String serializeAnalysis(Map<String, Object> analysis) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(analysis);
        } catch (Exception e) {
            logger.error("Failed to serialize analysis: {}", e.getMessage());
            return "{}";
        }
    }

    // Tool methods that can be called by the AI agent
    public String inspectIPs(List<String> ips) {
        try {
            List<Map<String, Object>> results = forensicTools.lookupMultipleIPs(ips);
            return objectMapper.writeValueAsString(results);
        } catch (Exception e) {
            return "Error inspecting IPs: " + e.getMessage();
        }
    }

    public String inspectURLs(List<String> urls) {
        try {
            List<Map<String, Object>> results = forensicTools.inspectMultipleURLs(urls);
            return objectMapper.writeValueAsString(results);
        } catch (Exception e) {
            return "Error inspecting URLs: " + e.getMessage();
        }
    }
}
