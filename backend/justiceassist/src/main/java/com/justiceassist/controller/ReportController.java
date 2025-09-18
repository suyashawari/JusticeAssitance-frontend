package com.justiceassist.controller;

import com.justiceassist.dto.ReportResponse;
import com.justiceassist.model.Report;
import com.justiceassist.model.User;
import com.justiceassist.service.AuthService;
import com.justiceassist.service.ReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportService reportService;
    private final AuthService authService;

    public ReportController(ReportService reportService, AuthService authService) {
        this.reportService = reportService;
        this.authService = authService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> submitReport(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        
        User user = authService.getUserByUsername(authentication.getName());
        Report report = reportService.submitReport(user.getId(), file);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Report submitted successfully");
        response.put("reportId", report.getId());
        response.put("status", report.getStatus().name());
        response.put("filename", report.getOriginalFilename());

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<ReportResponse>> getUserReports(Authentication authentication) {
        User user = authService.getUserByUsername(authentication.getName());
        List<ReportResponse> reports = reportService.getUserReports(user.getId());
        return ResponseEntity.ok(reports);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReportResponse> getReport(
            @PathVariable Long id,
            Authentication authentication) {
        
        User user = authService.getUserByUsername(authentication.getName());
        ReportResponse report = reportService.getReport(id, user.getId());
        return ResponseEntity.ok(report);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteReport(
            @PathVariable Long id,
            Authentication authentication) {
        
        User user = authService.getUserByUsername(authentication.getName());
        reportService.deleteReport(id, user.getId());

        Map<String, String> response = new HashMap<>();
        response.put("message", "Report deleted successfully");
        return ResponseEntity.ok(response);
    }
}
