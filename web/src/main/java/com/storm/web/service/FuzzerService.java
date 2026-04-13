package com.storm.web.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.storm.web.dto.request.FuzzRequest;
import com.storm.web.entity.Scan;
import com.storm.web.entity.ScanResult;
import com.storm.web.exception.ScanExecutionException;
import com.storm.web.repository.ScanRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class FuzzerService {
    
    private static final org.slf4j.Logger log = LoggerFactory.getLogger(FuzzerService.class);
    private static final String STORM_SRC_PATH = "/home/mehdi/IdeaProjects/STORM_PROJECT/Storm/src";
    private static final String WORDLISTS_PATH = "/home/mehdi/IdeaProjects/STORM_PROJECT/web/src/main/resources/wordlists";
    private static final java.util.regex.Pattern LOG_PATTERN = java.util.regex.Pattern.compile(".*\\|\\s*(https?://[^\\s]+)\\s*-->\\s*(\\d+)");
    private static volatile FuzzerResultHolder resultHolder;
    
    private final ScanRepository scanRepository;
    private final ObjectMapper objectMapper;
    private volatile ClassLoader stormClassLoader;
    
    public FuzzerService(ScanRepository scanRepository, ObjectMapper objectMapper, FuzzerResultHolder holder) {
        this.scanRepository = scanRepository;
        this.objectMapper = objectMapper;
        FuzzerService.resultHolder = holder;
    }
    
    public static FuzzerResultHolder getFuzzerResultHolder() {
        return resultHolder;
    }
    
    @PostConstruct
    public void init() {
        try {
            Path wordlistDir = Paths.get(WORDLISTS_PATH);
            if (!Files.exists(wordlistDir)) {
                Files.createDirectories(wordlistDir);
                log.info("Created wordlists directory: {}", wordlistDir);
            }
            this.stormClassLoader = createStormClassLoader();
        } catch (Exception e) {
            log.warn("Could not initialize storm classloader: {}", e.getMessage());
        }
    }
    
    private ClassLoader createStormClassLoader() {
        return new ClassLoader(getClass().getClassLoader()) {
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
    }
    
    @Transactional
    public Scan runFuzz(FuzzRequest request) {
        log.info("Starting directory fuzz: target={}, wordlist={}, threads={}",
                request.getTarget(), request.getWordlist(), request.getThreads());
        
        Scan scan = new Scan(request.getTarget(), "FUZZ", toJson(request));
        scan = scanRepository.save(scan);
        
        ByteArrayOutputStream capturedOutput = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        
        try {
            System.setOut(new PrintStream(capturedOutput, true));
            
            runFuzzerMain(request);
            
            System.setOut(originalOut);
            
            String output = capturedOutput.toString();
            List<ScanResult> scanResults = parseCapturedFuzzResults(request.getTarget(), output);
            
            for (ScanResult result : scanResults) {
                scan.addResult(result);
                
                if (result.getBanner() != null) {
                    int statusCode = Integer.parseInt(result.getBanner());
                    if (statusCode == 403) {
                        log.warn("FORBIDDEN path found: {}", result.getMetadata());
                    } else {
                        log.info("Found accessible path: {} (status: {})", result.getMetadata(), statusCode);
                    }
                }
            }
            
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scan = scanRepository.save(scan);
            
            log.info("Directory fuzz completed: target={}, found={} accessible paths",
                    request.getTarget(), scan.getResults().size());
            
        } catch (Exception e) {
            System.setOut(originalOut);
            log.error("Directory fuzz failed: target={}, error={}", request.getTarget(), e.getMessage(), e);
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scanRepository.save(scan);
            throw new ScanExecutionException("Directory fuzz failed: " + e.getMessage(), e);
        }
        
        return scan;
    }
    
    @Transactional
    public Scan runSubdomainFuzz(String target, String wordlist, int threads) {
        log.info("Starting subdomain fuzz: target={}, wordlist={}, threads={}",
                target, wordlist, threads);
        
        FuzzRequest req = new FuzzRequest();
        req.setTarget(target);
        req.setWordlist(wordlist);
        req.setThreads(threads);
        
        Scan scan = new Scan(target, "SUBDOMAIN_FUZZ", toJson(req));
        scan = scanRepository.save(scan);
        
        ByteArrayOutputStream capturedOutput = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        
        try {
            System.setOut(new PrintStream(capturedOutput, true));
            
            runSubdomainFuzzerMain(target, wordlist, threads);
            
            System.setOut(originalOut);
            
            String output = capturedOutput.toString();
            List<ScanResult> scanResults = parseCapturedSubdomainResults(target, output);
            
            for (ScanResult result : scanResults) {
                scan.addResult(result);
                log.info("Found subdomain: {}", result.getMetadata());
            }
            
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scan = scanRepository.save(scan);
            
            log.info("Subdomain fuzz completed: target={}, found={} subdomains",
                    target, scan.getResults().size());
            
        } catch (Exception e) {
            System.setOut(originalOut);
            log.error("Subdomain fuzz failed: target={}, error={}", target, e.getMessage(), e);
            scan.setCompletedAt(java.time.LocalDateTime.now());
            scanRepository.save(scan);
            throw new ScanExecutionException("Subdomain fuzz failed: " + e.getMessage(), e);
        }
        
        return scan;
    }
    
    private void runFuzzerMain(FuzzRequest request) throws Exception {
        ClassLoader loader = stormClassLoader != null ? stormClassLoader : createStormClassLoader();
        Class<?> mainClass = Class.forName("Main", true, loader);
        
        String wordlistPath = WORDLISTS_PATH + "/" + request.getWordlist();
        if (!Files.exists(Paths.get(wordlistPath))) {
            wordlistPath = STORM_SRC_PATH + "/" + request.getWordlist();
        }
        
        Class<?> fuzzerThreadClass = Class.forName("FuzzerThread", true, loader);
        Class<?> worldListReaderClass = Class.forName("WorldListReader", true, loader);
        
        Field urlField = fuzzerThreadClass.getDeclaredField("url");
        urlField.setAccessible(true);
        
        Field wordsField = fuzzerThreadClass.getDeclaredField("wordsChunk");
        wordsField.setAccessible(true);
        
        Field chunksField = worldListReaderClass.getDeclaredField("chunks");
        chunksField.setAccessible(true);
        
        Constructor<?> readerConstructor = worldListReaderClass.getDeclaredConstructor(String.class);
        readerConstructor.setAccessible(true);
        Object reader = readerConstructor.newInstance(wordlistPath);
        
        Method readMethod = worldListReaderClass.getMethod("read");
        readMethod.invoke(reader);
        
        Method splitMethod = worldListReaderClass.getMethod("splitToChunks", int.class);
        splitMethod.invoke(reader, request.getThreads());
        
        @SuppressWarnings("unchecked")
        List<List<String>> chunks = (List<List<String>>) chunksField.get(reader);
        
        List<Thread> threadList = new ArrayList<>();
        for (final List<String> chunk : chunks) {
            Thread fuzzerThread = new Thread(new FuzzerRunnable(request.getTarget(), chunk, 
                    fuzzerThreadClass, urlField, wordsField));
            threadList.add(fuzzerThread);
            fuzzerThread.start();
        }
        
        for (Thread t : threadList) {
            t.join();
        }
        
        try {
            Class<?> loggerClass = Class.forName("Logger", true, loader);
            Method printSummary = loggerClass.getMethod("printSummary");
            printSummary.invoke(null);
        } catch (Exception ignored) {}
    }
    
    private void runSubdomainFuzzerMain(String target, String wordlist, int threads) throws Exception {
        ClassLoader loader = stormClassLoader != null ? stormClassLoader : createStormClassLoader();
        
        String wordlistPath = WORDLISTS_PATH + "/" + wordlist;
        if (!Files.exists(Paths.get(wordlistPath))) {
            wordlistPath = STORM_SRC_PATH + "/" + wordlist;
        }
        
        Class<?> worldListReaderClass = Class.forName("WorldListReader", true, loader);
        Class<?> subdomainClass = Class.forName("SubDomainFuzzer", true, loader);
        
        Field chunksField = worldListReaderClass.getDeclaredField("chunks");
        chunksField.setAccessible(true);
        
        Constructor<?> readerConstructor = worldListReaderClass.getDeclaredConstructor(String.class);
        readerConstructor.setAccessible(true);
        Object reader = readerConstructor.newInstance(wordlistPath);
        
        Method readMethod = worldListReaderClass.getMethod("read");
        readMethod.invoke(reader);
        
        Method splitMethod = worldListReaderClass.getMethod("splitToChunks", int.class);
        splitMethod.invoke(reader, threads);
        
        @SuppressWarnings("unchecked")
        List<List<String>> chunks = (List<List<String>>) chunksField.get(reader);
        
        List<Thread> threadList = new ArrayList<>();
        for (final List<String> chunk : chunks) {
            Thread subdomainThread = new Thread(new SubdomainRunnable(target, chunk, subdomainClass));
            threadList.add(subdomainThread);
            subdomainThread.start();
        }
        
        for (Thread t : threadList) {
            t.join();
        }
    }
    
    private List<ScanResult> parseFuzzerResults(String target, Path logFile, long startPosition) throws IOException {
        List<ScanResult> results = new ArrayList<>();
        
        if (!Files.exists(logFile)) {
            return results;
        }
        
        String normalizedTarget = target.toLowerCase().replaceFirst("^https?://", "");
        
        try (BufferedReader reader = Files.newBufferedReader(logFile)) {
            reader.skip(startPosition);
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher matcher = LOG_PATTERN.matcher(line);
                if (matcher.find()) {
                    String url = matcher.group(1);
                    String statusCode = matcher.group(2);
                    
                    String normalizedUrl = url.toLowerCase().replaceFirst("^https?://", "");
                    if (!normalizedUrl.startsWith(normalizedTarget)) {
                        continue;
                    }
                    
                    ScanResult result = new ScanResult(target);
                    result.setService("HTTP");
                    result.setBanner(statusCode);
                    result.setRisk("UNKNOWN");
                    result.setMetadata(url);
                    results.add(result);
                }
            }
        }
        
        return results;
    }
    
    private List<ScanResult> parseSubdomainResults(String target, Path logFile, long startPosition) throws IOException {
        List<ScanResult> results = new ArrayList<>();
        
        if (!Files.exists(logFile)) {
            return results;
        }
        
        String normalizedTarget = target.toLowerCase().replaceFirst("^https?://", "");
        
        try (BufferedReader reader = Files.newBufferedReader(logFile)) {
            reader.skip(startPosition);
            String line;
            while ((line = reader.readLine()) != null) {
                Matcher matcher = LOG_PATTERN.matcher(line);
                if (matcher.find()) {
                    String url = matcher.group(1);
                    String statusCode = matcher.group(2);
                    
                    String normalizedUrl = url.toLowerCase().replaceFirst("^https?://", "");
                    if (!normalizedUrl.startsWith(normalizedTarget)) {
                        continue;
                    }
                    
                    ScanResult result = new ScanResult(target);
                    result.setService("DNS");
                    result.setBanner(statusCode);
                    result.setRisk("UNKNOWN");
                    result.setMetadata(url);
                    results.add(result);
                }
            }
        }
        
        return results;
    }
    
    private List<ScanResult> parseCapturedFuzzResults(String target, String capturedOutput) {
        List<ScanResult> results = new ArrayList<>();
        
        if (capturedOutput == null || capturedOutput.isEmpty()) {
            return results;
        }
        
        String normalizedTarget = target.toLowerCase().replaceFirst("^https?://", "");
        Pattern hitPattern = Pattern.compile("\\[HIT\\][^\\|]*\\|\\s*(https?://[^\\s]+)\\s*-->\\s*(\\d+)");
        
        for (String line : capturedOutput.split("\\n")) {
            Matcher matcher = hitPattern.matcher(line);
            if (matcher.find()) {
                String url = matcher.group(1);
                String statusCode = matcher.group(2);
                
                String normalizedUrl = url.toLowerCase().replaceFirst("^https?://", "");
                if (!normalizedUrl.startsWith(normalizedTarget)) {
                    continue;
                }
                
                ScanResult result = new ScanResult(target);
                result.setService("HTTP");
                result.setBanner(statusCode);
                result.setRisk("UNKNOWN");
                result.setMetadata(url);
                results.add(result);
            }
        }
        
        return results;
    }
    
    private List<ScanResult> parseCapturedSubdomainResults(String target, String capturedOutput) {
        List<ScanResult> results = new ArrayList<>();
        
        if (capturedOutput == null || capturedOutput.isEmpty()) {
            return results;
        }
        
        String normalizedTarget = target.toLowerCase().replaceFirst("^https?://", "");
        Pattern hitPattern = Pattern.compile("\\[HIT\\][^\\|]*\\|\\s*(https?://[^\\s]+)\\s*-->\\s*(\\d+)");
        
        for (String line : capturedOutput.split("\\n")) {
            Matcher matcher = hitPattern.matcher(line);
            if (matcher.find()) {
                String url = matcher.group(1);
                String statusCode = matcher.group(2);
                
                String normalizedUrl = url.toLowerCase().replaceFirst("^https?://", "");
                if (!normalizedUrl.startsWith(normalizedTarget)) {
                    continue;
                }
                
                ScanResult result = new ScanResult(target);
                result.setService("DNS");
                result.setBanner(statusCode);
                result.setRisk("UNKNOWN");
                result.setMetadata(url);
                results.add(result);
            }
        }
        
        return results;
    }
    
    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "{}";
        }
    }
    
    private static class FuzzerRunnable implements Runnable {
        private final String target;
        private final List<String> chunk;
        private final Class<?> fuzzerClass;
        private final Field urlField;
        private final Field wordsField;
        
        FuzzerRunnable(String target, List<String> chunk, Class<?> fuzzerClass, 
                       Field urlField, Field wordsField) {
            this.target = target;
            this.chunk = chunk;
            this.fuzzerClass = fuzzerClass;
            this.urlField = urlField;
            this.wordsField = wordsField;
        }
        
        @Override
        public void run() {
            try {
                Constructor<?> fuzzerConstructor = fuzzerClass.getDeclaredConstructor(List.class, String.class);
                fuzzerConstructor.setAccessible(true);
                Object fuzzer = fuzzerConstructor.newInstance(chunk, target);
                
                Method runMethod = fuzzerClass.getMethod("run");
                runMethod.invoke(fuzzer);
            } catch (Exception e) {
                // Silently ignore fuzzer errors
            }
        }
    }
    
    private static class SubdomainRunnable implements Runnable {
        private final String target;
        private final List<String> chunk;
        private final Class<?> subdomainClass;
        
        SubdomainRunnable(String target, List<String> chunk, Class<?> subdomainClass) {
            this.target = target;
            this.chunk = chunk;
            this.subdomainClass = subdomainClass;
        }
        
        @Override
        public void run() {
            try {
                Constructor<?> subdomainConstructor = subdomainClass.getDeclaredConstructor(List.class, String.class);
                subdomainConstructor.setAccessible(true);
                Object subdomain = subdomainConstructor.newInstance(chunk, target);
                
                Method runMethod = subdomainClass.getMethod("run");
                runMethod.invoke(subdomain);
            } catch (Exception e) {
                // Silently ignore subdomain errors
            }
        }
    }
}
