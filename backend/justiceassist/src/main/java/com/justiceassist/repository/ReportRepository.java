package com.justiceassist.repository;

import com.justiceassist.model.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {
    
    List<Report> findByUserId(Long userId);
    
    List<Report> findByUserIdOrderByCreatedAtDesc(Long userId);
    
    List<Report> findByStatus(Report.Status status);
    
    @Query("SELECT COUNT(r) FROM Report r WHERE r.status = ?1")
    long countByStatus(Report.Status status);
    
    @Query("SELECT r.status, COUNT(r) FROM Report r GROUP BY r.status")
    List<Object[]> getStatusCounts();
    
    @Query("SELECT COUNT(r) FROM Report r WHERE r.userId = ?1")
    long countByUserId(Long userId);
}
