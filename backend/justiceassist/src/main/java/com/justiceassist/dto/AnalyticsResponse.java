package com.justiceassist.dto;

import java.util.Map;

public class AnalyticsResponse {

    private long totalReports;
    private long pendingReports;
    private long analyzedReports;
    private long failedReports;
    private long totalUsers;
    private Map<String, Long> statusBreakdown;

    public AnalyticsResponse() {
    }

    // Getters and Setters
    public long getTotalReports() {
        return totalReports;
    }

    public void setTotalReports(long totalReports) {
        this.totalReports = totalReports;
    }

    public long getPendingReports() {
        return pendingReports;
    }

    public void setPendingReports(long pendingReports) {
        this.pendingReports = pendingReports;
    }

    public long getAnalyzedReports() {
        return analyzedReports;
    }

    public void setAnalyzedReports(long analyzedReports) {
        this.analyzedReports = analyzedReports;
    }

    public long getFailedReports() {
        return failedReports;
    }

    public void setFailedReports(long failedReports) {
        this.failedReports = failedReports;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public Map<String, Long> getStatusBreakdown() {
        return statusBreakdown;
    }

    public void setStatusBreakdown(Map<String, Long> statusBreakdown) {
        this.statusBreakdown = statusBreakdown;
    }
}
