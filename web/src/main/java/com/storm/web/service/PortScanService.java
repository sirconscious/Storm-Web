package com.storm.web.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storm.web.dto.request.PortScanRequest;
import com.storm.web.entity.Scan;
import com.storm.web.entity.ScanResult;
import com.storm.web.exception.ScanExecutionException;
import com.storm.web.repository.ScanRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class PortScanService {
    
    private static final Logger log = LoggerFactory.getLogger(PortScanService.class);
    private static final String STORM_SRC_PATH = "/home/mehdi/IdeaProjects/STORM_PROJECT/Storm/src";
    
    private final ScanRepository scanRepository;
    private final ObjectMapper objectMapper;
    
    public PortScanService(ScanRepository scanRepository, ObjectMapper objectMapper) {
        this.scanRepository = scanRepository;
        this.objectMapper = objectMapper;
    }
    
    @Transactional
    public Scan runPortScan(PortScanRequest request) {
        log.info("Starting port scan: target={}, ports={}-{}, threads={}, timeout={}ms",
                request.getHost(), request.getStartPort(), request.getEndPort(),
                request.getThreads(), request.getTimeoutMs());
        
        Scan scan = new Scan(request.getHost(), "PORT_SCAN", toJson(request));
        scan = scanRepository.save(scan);
        
        try {
            Class<?> scannerClass = loadClass("PortScanner");
            clearStaticResults(scannerClass);
            
            String[] args = {
                request.getHost(),
                String.valueOf(request.getStartPort()),
                String.valueOf(request.getEndPort()),
                String.valueOf(request.getThreads()),
                String.valueOf(request.getTimeoutMs())
            };
            
            redirectOutput(() -> {
                try {
                    Method main = scannerClass.getMethod("main", String[].class);
                    main.invoke(null, (Object) args);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            
            @SuppressWarnings("unchecked")
            Map<Integer, String> results = (Map<Integer, String>) getStaticField(scannerClass, "results");
            
            if (results != null) {
                for (Map.Entry<Integer, String> entry : results.entrySet()) {
                    ScanResult result = new ScanResult(request.getHost());
                    result.setPort(entry.getKey());
                    result.setBanner(entry.getValue());
                    result.setRisk("UNKNOWN");
                    result.setService(getServiceName(entry.getKey()));
                    scan.addResult(result);
                    log.debug("Found open port: {} - {}", entry.getKey(), entry.getValue());
                }
            }
            
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scan = scanRepository.save(scan);
            
            log.info("Port scan completed: target={}, found={} open ports",
                    request.getHost(), scan.getResults().size());
            
        } catch (Exception e) {
            log.error("Port scan failed: target={}, error={}", request.getHost(), e.getMessage(), e);
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scanRepository.save(scan);
            throw new ScanExecutionException("Port scan failed: " + e.getMessage(), e);
        }
        
        return scan;
    }
    
    private Class<?> loadClass(String className) throws ClassNotFoundException {
        ClassLoader loader = new ClassLoader(getClass().getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                String fileName = STORM_SRC_PATH + "/" + name + ".class";
                try {
                    byte[] bytes = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(fileName));
                    return defineClass(name, bytes, 0, bytes.length);
                } catch (Exception e) {
                    throw new ClassNotFoundException(name, e);
                }
            }
        };
        return Class.forName(className, true, loader);
    }
    
    private void clearStaticResults(Class<?> clazz) throws Exception {
        try {
            Field resultsField = clazz.getDeclaredField("results");
            resultsField.setAccessible(true);
            Object results = resultsField.get(null);
            if (results instanceof Map) {
                ((Map<?, ?>) results).clear();
            } else if (results instanceof java.util.List) {
                ((java.util.List<?>) results).clear();
            }
        } catch (NoSuchFieldException e) {
            // Field doesn't exist, skip
        }
        
        try {
            Field countField = clazz.getDeclaredField("scannedCount");
            countField.setAccessible(true);
            Object counter = countField.get(null);
            if (counter instanceof AtomicInteger) {
                ((AtomicInteger) counter).set(0);
            }
        } catch (NoSuchFieldException e) {
            // Field doesn't exist, skip
        }
    }
    
    private Object getStaticField(Class<?> clazz, String fieldName) throws Exception {
        Field field = clazz.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(null);
    }
    
    private void redirectOutput(Runnable action) throws Exception {
        PrintStream originalOut = System.out;
        PrintStream originalErr = System.err;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        
        try {
            System.setOut(new PrintStream(baos, true));
            System.setErr(new PrintStream(baos, true));
            action.run();
        } finally {
            System.setOut(originalOut);
            System.setErr(originalErr);
        }
    }
    
    private String getServiceName(int port) {
        switch (port) {
            case 21: return "FTP";
            case 22: return "SSH";
            case 23: return "Telnet";
            case 25: case 587: return "SMTP";
            case 53: return "DNS";
            case 80: case 8080: return "HTTP";
            case 110: return "POP3";
            case 143: return "IMAP";
            case 443: case 8443: return "HTTPS";
            case 445: return "SMB";
            case 3306: return "MySQL";
            case 3389: return "RDP";
            case 5900: return "VNC";
            default: return "Unknown";
        }
    }
    
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
