package com.storm.web.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storm.web.dto.request.HostDiscoveryRequest;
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
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class HostDiscoveryService {
    
    private static final Logger log = LoggerFactory.getLogger(HostDiscoveryService.class);
    private static final String STORM_SRC_PATH = "/home/mehdi/IdeaProjects/STORM_PROJECT/Storm/src";
    
    private final ScanRepository scanRepository;
    private final ObjectMapper objectMapper;
    
    public HostDiscoveryService(ScanRepository scanRepository, ObjectMapper objectMapper) {
        this.scanRepository = scanRepository;
        this.objectMapper = objectMapper;
    }
    
    @Transactional
    public Scan runHostDiscovery(HostDiscoveryRequest request) {
        log.info("Starting host discovery: target={}, threads={}, timeout={}ms",
                request.getTarget(), request.getThreads(), request.getTimeoutMs());
        
        Scan scan = new Scan(request.getTarget(), "HOST_DISCOVERY", toJson(request));
        scan = scanRepository.save(scan);
        
        try {
            Class<?> scannerClass = loadClass("HostDiscovery");
            clearStaticResults(scannerClass);
            
            String[] args = {
                request.getTarget(),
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
            Map<String, List<Integer>> results = (Map<String, List<Integer>>) getStaticField(scannerClass, "aliveHosts");
            
            if (results != null) {
                for (Map.Entry<String, List<Integer>> entry : results.entrySet()) {
                    ScanResult result = new ScanResult(entry.getKey());
                    result.setService("Host");
                    result.setRisk("UNKNOWN");
                    result.setMetadata(toJson(entry.getValue()));
                    scan.addResult(result);
                    log.debug("Found alive host: {} with ports: {}", entry.getKey(), entry.getValue());
                }
            }
            
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scan = scanRepository.save(scan);
            
            log.info("Host discovery completed: target={}, found={} alive hosts",
                    request.getTarget(), scan.getResults().size());
            
        } catch (Exception e) {
            log.error("Host discovery failed: target={}, error={}", request.getTarget(), e.getMessage(), e);
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scanRepository.save(scan);
            throw new ScanExecutionException("Host discovery failed: " + e.getMessage(), e);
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
            Field aliveHostsField = clazz.getDeclaredField("aliveHosts");
            aliveHostsField.setAccessible(true);
            Object results = aliveHostsField.get(null);
            if (results instanceof Map) {
                ((Map<?, ?>) results).clear();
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
            return "[]";
        }
    }
}
