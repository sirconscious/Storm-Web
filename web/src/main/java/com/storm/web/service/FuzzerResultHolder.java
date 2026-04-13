package com.storm.web.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class FuzzerResultHolder {
    
    public static class FuzzResult {
        public final String threadName;
        public final String url;
        public final int statusCode;
        public final long timestamp;
        
        public FuzzResult(String threadName, String url, int statusCode) {
            this.threadName = threadName;
            this.url = url;
            this.statusCode = statusCode;
            this.timestamp = System.currentTimeMillis();
        }
        
        @Override
        public String toString() {
            return String.format("[%s] %s --> %d", threadName, url, statusCode);
        }
    }
    
    public final CopyOnWriteArrayList<FuzzResult> results = new CopyOnWriteArrayList<>();
    public volatile String currentTarget = "";
    
    public void clear() {
        results.clear();
    }
    
    public void setCurrentTarget(String target) {
        currentTarget = target;
    }
    
    public void addResult(String threadName, String url, int statusCode) {
        results.add(new FuzzResult(threadName, url, statusCode));
    }
    
    public List<FuzzResult> getResults() {
        return new ArrayList<>(results);
    }
    
    public List<FuzzResult> getResultsForTarget(String target) {
        String normalizedTarget = target.toLowerCase().replaceFirst("^https?://", "");
        List<FuzzResult> filtered = new ArrayList<>();
        for (FuzzResult r : results) {
            String normalizedUrl = r.url.toLowerCase().replaceFirst("^https?://", "");
            if (normalizedUrl.startsWith(normalizedTarget)) {
                filtered.add(r);
            }
        }
        return filtered;
    }
}
