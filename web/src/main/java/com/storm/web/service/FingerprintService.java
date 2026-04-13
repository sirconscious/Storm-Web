package com.storm.web.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storm.web.dto.request.FingerprintRequest;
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
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class FingerprintService {
    
    private static final Logger log = LoggerFactory.getLogger(FingerprintService.class);
    private static final String STORM_SRC_PATH = "/home/mehdi/IdeaProjects/STORM_PROJECT/Storm/src";
    
    private final ScanRepository scanRepository;
    private final ObjectMapper objectMapper;
    
    public FingerprintService(ScanRepository scanRepository, ObjectMapper objectMapper) {
        this.scanRepository = scanRepository;
        this.objectMapper = objectMapper;
    }
    
    @Transactional
    public Scan runFingerprint(FingerprintRequest request) {
        log.info("Starting fingerprint scan: host={}, ports={}, timeout={}ms",
                request.getHost(), request.getPorts(), request.getTimeoutMs());
        
        Scan scan = new Scan(request.getHost(), "FINGERPRINT", toJson(request));
        scan = scanRepository.save(scan);
        
        try {
            Class<?> scannerClass = loadClass("ServiceFingerprinter");
            clearStaticResults(scannerClass);
            
            String[] args = {
                request.getHost(),
                request.getPorts(),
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
            List<Object> results = (List<Object>) getStaticField(scannerClass, "results");
            
            if (results != null) {
                for (Object resultObj : results) {
                    ScanResult result = extractFingerprintResult(request.getHost(), resultObj);
                    scan.addResult(result);
                    
                    if ("CRITICAL".equals(result.getRisk()) || "HIGH".equals(result.getRisk())) {
                        log.warn("RISKY finding: {}:{} - {} - {} - {}",
                                request.getHost(), result.getPort(), result.getService(),
                                result.getSoftware(), result.getRiskDetail());
                    } else {
                        log.debug("Fingerprinted: {}:{} - {} {} ({})",
                                request.getHost(), result.getPort(), result.getService(),
                                result.getSoftware(), result.getRisk());
                    }
                }
            }
            
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scan = scanRepository.save(scan);
            
            log.info("Fingerprint scan completed: host={}, fingerprinted={} services",
                    request.getHost(), scan.getResults().size());
            
        } catch (Exception e) {
            log.error("Fingerprint scan failed: host={}, error={}", request.getHost(), e.getMessage(), e);
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scanRepository.save(scan);
            throw new ScanExecutionException("Fingerprint scan failed: " + e.getMessage(), e);
        }
        
        return scan;
    }
    
    private ScanResult extractFingerprintResult(String host, Object resultObj) throws Exception {
        ScanResult result = new ScanResult(host);
        
        result.setPort(getIntField(resultObj, "port"));
        result.setService(getStringField(resultObj, "serviceName"));
        result.setSoftware(getStringField(resultObj, "software"));
        result.setVersion(getStringField(resultObj, "version"));
        result.setBanner(getStringField(resultObj, "rawBanner"));
        result.setRisk(getStringField(resultObj, "risk"));
        result.setRiskDetail(getStringField(resultObj, "riskDetail"));
        
        return result;
    }
    
    private int getIntField(Object obj, String fieldName) throws Exception {
        Field field = findField(obj.getClass(), fieldName);
        if (field != null) {
            field.setAccessible(true);
            Object value = field.get(obj);
            if (value instanceof Integer) {
                return (Integer) value;
            }
        }
        return 0;
    }
    
    private String getStringField(Object obj, String fieldName) throws Exception {
        Field field = findField(obj.getClass(), fieldName);
        if (field != null) {
            field.setAccessible(true);
            Object value = field.get(obj);
            return value != null ? value.toString() : null;
        }
        return null;
    }
    
    private Field findField(Class<?> clazz, String fieldName) {
        while (clazz != null) {
            try {
                return clazz.getDeclaredField(fieldName);
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }
        return null;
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
            if (results instanceof List) {
                ((List<?>) results).clear();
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
    
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
}
