package com.storm.web.repository;

import com.storm.web.entity.ScanResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScanResultRepository extends JpaRepository<ScanResult, Long> {
    List<ScanResult> findByScanIdOrderByPortAsc(Long scanId);
    
    @Modifying
    @Query("DELETE FROM ScanResult sr WHERE sr.scan.id = :scanId")
    void deleteByScanId(@Param("scanId") Long scanId);
}
