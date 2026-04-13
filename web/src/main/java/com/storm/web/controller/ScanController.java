package com.storm.web.controller;

import com.storm.web.dto.request.*;
import com.storm.web.entity.Scan;
import com.storm.web.exception.ScanNotFoundException;
import com.storm.web.repository.ScanRepository;
import com.storm.web.repository.ScanResultRepository;
import com.storm.web.service.*;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/scan")
@CrossOrigin(origins = "http://localhost:3000")
public class ScanController {
    
    private static final Logger log = LoggerFactory.getLogger(ScanController.class);
    
    private final PortScanService portScanService;
    private final HostDiscoveryService hostDiscoveryService;
    private final FingerprintService fingerprintService;
    private final FuzzerService fuzzerService;
    private final ReconService reconService;
    private final ScanRepository scanRepository;
    private final ScanResultRepository scanResultRepository;
    
    public ScanController(PortScanService portScanService,
                         HostDiscoveryService hostDiscoveryService,
                         FingerprintService fingerprintService,
                         FuzzerService fuzzerService,
                         ReconService reconService,
                         ScanRepository scanRepository,
                         ScanResultRepository scanResultRepository) {
        this.portScanService = portScanService;
        this.hostDiscoveryService = hostDiscoveryService;
        this.fingerprintService = fingerprintService;
        this.fuzzerService = fuzzerService;
        this.reconService = reconService;
        this.scanRepository = scanRepository;
        this.scanResultRepository = scanResultRepository;
    }
    
    @PostMapping("/ports")
    public ResponseEntity<Scan> portScan(@Valid @RequestBody PortScanRequest request) {
        log.info("POST /api/scan/ports - host={}", request.getHost());
        
        if (request.getEndPort() < request.getStartPort()) {
            throw new IllegalArgumentException("End port must be greater than or equal to start port");
        }
        
        Scan scan = portScanService.runPortScan(request);
        return ResponseEntity.ok(scan);
    }
    
    @PostMapping("/discover")
    public ResponseEntity<Scan> hostDiscovery(@Valid @RequestBody HostDiscoveryRequest request) {
        log.info("POST /api/scan/discover - target={}", request.getTarget());
        Scan scan = hostDiscoveryService.runHostDiscovery(request);
        return ResponseEntity.ok(scan);
    }
    
    @PostMapping("/fingerprint")
    public ResponseEntity<Scan> fingerprint(@Valid @RequestBody FingerprintRequest request) {
        log.info("POST /api/scan/fingerprint - host={}, ports={}", request.getHost(), request.getPorts());
        Scan scan = fingerprintService.runFingerprint(request);
        return ResponseEntity.ok(scan);
    }
    
    @PostMapping("/fuzz")
    public ResponseEntity<Scan> fuzz(@Valid @RequestBody FuzzRequest request) {
        log.info("POST /api/scan/fuzz - target={}", request.getTarget());
        
        if (!request.getTarget().startsWith("http://") && !request.getTarget().startsWith("https://")) {
            request.setTarget("http://" + request.getTarget());
        }
        
        Scan scan = fuzzerService.runFuzz(request);
        return ResponseEntity.ok(scan);
    }
    
    @PostMapping("/recon")
    public ResponseEntity<Scan> fullRecon(@Valid @RequestBody ReconRequest request) {
        log.info("POST /api/scan/recon - webTarget={}, networkTarget={}",
                request.getWebTarget(), request.getNetworkTarget());
        
        if (request.getWebTarget() == null && request.getNetworkTarget() == null) {
            throw new IllegalArgumentException("At least one of webTarget or networkTarget must be provided");
        }
        
        Scan scan = reconService.runFullRecon(request);
        return ResponseEntity.ok(scan);
    }
    
    @GetMapping("/history")
    public ResponseEntity<List<Scan>> history() {
        log.info("GET /api/scan/history");
        List<Scan> scans = scanRepository.findAllByOrderByStartedAtDesc();
        return ResponseEntity.ok(scans);
    }
    
    @GetMapping("/history/{id}")
    public ResponseEntity<Scan> getScan(@PathVariable Long id) {
        log.info("GET /api/scan/history/{}", id);
        Scan scan = scanRepository.findById(id)
                .orElseThrow(() -> new ScanNotFoundException(id));
        return ResponseEntity.ok(scan);
    }
    
    @DeleteMapping("/history/{id}")
    @Transactional
    public ResponseEntity<Void> deleteScan(@PathVariable Long id) {
        log.info("DELETE /api/scan/history/{}", id);
        
        if (!scanRepository.existsById(id)) {
            throw new ScanNotFoundException(id);
        }
        
        scanResultRepository.deleteByScanId(id);
        scanRepository.deleteById(id);
        
        return ResponseEntity.noContent().build();
    }
}
