package com.justiceassist.controller;

import com.justiceassist.dto.AnalyticsResponse;
import com.justiceassist.dto.ReportResponse;
import com.justiceassist.model.Report;
import com.justiceassist.repository.ReportRepository;
import com.justiceassist.repository.UserRepository;
import com.justiceassist.service.ReportService;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final ReportService reportService;
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String MAINTENANCE_FLAG_KEY = "maintenance_mode";
    private static final Path MAINTENANCE_FLAG_FILE = Paths.get("./data/maintenance.flag");

    public AdminController(ReportService reportService, 
                          ReportRepository reportRepository,
                          UserRepository userRepository,
                          RedisTemplate<String, Object> redisTemplate) {
        this.reportService = reportService;
        this.reportRepository = reportRepository;
        this.userRepository = userRepository;
        this.redisTemplate = redisTemplate;
    }

    @GetMapping("/reports")
    public ResponseEntity<List<ReportResponse>> getAllReports() {
        List<ReportResponse> reports = reportService.getAllReports();
        return ResponseEntity.ok(reports);
    }

    @GetMapping("/reports/{id}")
    public ResponseEntity<ReportResponse> getReportById(@PathVariable Long id) {
        ReportResponse report = reportService.getReportAdmin(id);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/analytics")
    public ResponseEntity<AnalyticsResponse> getAnalytics() {
        AnalyticsResponse analytics = new AnalyticsResponse();
        
        analytics.setTotalReports(reportRepository.count());
        analytics.setTotalUsers(userRepository.count());
        analytics.setPendingReports(reportRepository.countByStatus(Report.Status.PENDING));
        analytics.setAnalyzedReports(reportRepository.countByStatus(Report.Status.ANALYZED));
        analytics.setFailedReports(reportRepository.countByStatus(Report.Status.FAILED));

        // Get status breakdown
        Map<String, Long> statusBreakdown = new HashMap<>();
        List<Object[]> statusCounts = reportRepository.getStatusCounts();
        for (Object[] row : statusCounts) {
            Report.Status status = (Report.Status) row[0];
            Long count = (Long) row[1];
            statusBreakdown.put(status.name(), count);
        }
        analytics.setStatusBreakdown(statusBreakdown);

        return ResponseEntity.ok(analytics);
    }

    @GetMapping("/maintenance")
    public ResponseEntity<Map<String, Object>> getMaintenanceStatus() {
        Map<String, Object> response = new HashMap<>();
        response.put("maintenance_mode", isMaintenanceModeEnabled());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/maintenance")
    public ResponseEntity<Map<String, Object>> setMaintenanceMode(@RequestBody Map<String, Boolean> request) {
        boolean enabled = request.getOrDefault("enabled", false);
        
        try {
            if (enabled) {
                enableMaintenanceMode();
            } else {
                disableMaintenanceMode();
            }
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Failed to update maintenance mode: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Maintenance mode " + (enabled ? "enabled" : "disabled"));
        response.put("maintenance_mode", enabled);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/settings")
    public ResponseEntity<Map<String, Object>> updateSettings(@RequestBody Map<String, Object> settings) {
        // Store settings in Redis with 24 hour expiry
        for (Map.Entry<String, Object> entry : settings.entrySet()) {
            redisTemplate.opsForValue().set("setting:" + entry.getKey(), entry.getValue(), 24, TimeUnit.HOURS);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Settings updated successfully");
        response.put("updated_keys", settings.keySet());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/settings/{key}")
    public ResponseEntity<Map<String, Object>> getSetting(@PathVariable String key) {
        Object value = redisTemplate.opsForValue().get("setting:" + key);
        
        Map<String, Object> response = new HashMap<>();
        response.put("key", key);
        response.put("value", value);
        return ResponseEntity.ok(response);
    }

    private boolean isMaintenanceModeEnabled() {
        // Check Redis first
        try {
            Object value = redisTemplate.opsForValue().get(MAINTENANCE_FLAG_KEY);
            if (value != null) {
                return Boolean.parseBoolean(value.toString());
            }
        } catch (Exception e) {
            // Redis not available, check file
        }

        // Fallback to file-based check
        return Files.exists(MAINTENANCE_FLAG_FILE);
    }

    private void enableMaintenanceMode() throws IOException {
        // Set in Redis
        try {
            redisTemplate.opsForValue().set(MAINTENANCE_FLAG_KEY, true);
        } catch (Exception e) {
            // Redis not available, use file
        }

        // Also create file flag
        Files.createDirectories(MAINTENANCE_FLAG_FILE.getParent());
        if (!Files.exists(MAINTENANCE_FLAG_FILE)) {
            Files.createFile(MAINTENANCE_FLAG_FILE);
        }
    }

    private void disableMaintenanceMode() throws IOException {
        // Remove from Redis
        try {
            redisTemplate.delete(MAINTENANCE_FLAG_KEY);
        } catch (Exception e) {
            // Redis not available
        }

        // Remove file flag
        Files.deleteIfExists(MAINTENANCE_FLAG_FILE);
    }
}
