package com.storm.web.repository;

import com.storm.web.entity.Scan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ScanRepository extends JpaRepository<Scan, Long> {
    List<Scan> findByTypeOrderByStartedAtDesc(String type);
    List<Scan> findAllByOrderByStartedAtDesc();
}
