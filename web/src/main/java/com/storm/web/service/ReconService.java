package com.storm.web.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storm.web.dto.request.FuzzRequest;
import com.storm.web.dto.request.HostDiscoveryRequest;
import com.storm.web.dto.request.ReconRequest;
import com.storm.web.entity.Scan;
import com.storm.web.entity.ScanResult;
import com.storm.web.exception.ScanExecutionException;
import com.storm.web.repository.ScanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ReconService {
    
    private static final Logger log = LoggerFactory.getLogger(ReconService.class);
    
    private final ScanRepository scanRepository;
    private final PortScanService portScanService;
    private final HostDiscoveryService hostDiscoveryService;
    private final FingerprintService fingerprintService;
    private final FuzzerService fuzzerService;
    private final ObjectMapper objectMapper;
    
    public ReconService(ScanRepository scanRepository,
                        PortScanService portScanService,
                        HostDiscoveryService hostDiscoveryService,
                        FingerprintService fingerprintService,
                        FuzzerService fuzzerService,
                        ObjectMapper objectMapper) {
        this.scanRepository = scanRepository;
        this.portScanService = portScanService;
        this.hostDiscoveryService = hostDiscoveryService;
        this.fingerprintService = fingerprintService;
        this.fuzzerService = fuzzerService;
        this.objectMapper = objectMapper;
    }
    
    @Transactional
    public Scan runFullRecon(ReconRequest request) {
        log.info("Starting full recon: webTarget={}, networkTarget={}",
                request.getWebTarget(), request.getNetworkTarget());
        
        Scan scan = new Scan(
                (request.getWebTarget() != null ? request.getWebTarget() : request.getNetworkTarget()),
                "RECON",
                toJson(request)
        );
        scan = scanRepository.save(scan);
        
        try {
            List<ScanResult> allResults = new ArrayList<>();
            
            if (request.getNetworkTarget() != null) {
                Scan hostScan = runHostDiscovery(request.getNetworkTarget());
                allResults.addAll(hostScan.getResults());
                log.info("Recon: host discovery found {} hosts", hostScan.getResults().size());
            }
            
            if (request.getWebTarget() != null) {
                Scan fuzzScan = runFuzz(request.getWebTarget(), request.getWordlist(), request.getThreads());
                allResults.addAll(fuzzScan.getResults());
                log.info("Recon: directory fuzz found {} paths", fuzzScan.getResults().size());
                
                Scan subdomainScan = runSubdomainFuzz(request.getWebTarget(), 
                        request.getSubdomainsWordlist(), request.getThreads());
                allResults.addAll(subdomainScan.getResults());
                log.info("Recon: subdomain fuzz found {} subdomains", subdomainScan.getResults().size());
            }
            
            for (ScanResult result : allResults) {
                scan.addResult(result);
            }
            
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scan = scanRepository.save(scan);
            
            log.info("Full recon completed: found {} total results", scan.getResults().size());
            
        } catch (Exception e) {
            log.error("Full recon failed: {}", e.getMessage(), e);
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scanRepository.save(scan);
            throw new ScanExecutionException("Full recon failed: " + e.getMessage(), e);
        }
        
        return scan;
    }
    
    private Scan runHostDiscovery(String target) {
        HostDiscoveryRequest request = new HostDiscoveryRequest();
        request.setTarget(target);
        request.setThreads(10);
        request.setTimeoutMs(200);
        return hostDiscoveryService.runHostDiscovery(request);
    }
    
    private Scan runFuzz(String target, String wordlist, int threads) {
        FuzzRequest request = new FuzzRequest();
        request.setTarget(target);
        request.setWordlist(wordlist != null ? wordlist : "common.txt");
        request.setThreads(threads > 0 ? threads : 10);
        return fuzzerService.runFuzz(request);
    }
    
    private Scan runSubdomainFuzz(String target, String wordlist, int threads) {
        return fuzzerService.runSubdomainFuzz(
                target,
                wordlist != null ? wordlist : "subdomains.txt",
                threads > 0 ? threads : 10
        );
    }
    
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
