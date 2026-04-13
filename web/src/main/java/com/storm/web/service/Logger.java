package com.storm.web.service;

public class Logger {
    
    private static final String TIMESTAMP_FORMAT = "HH:mm:ss";
    
    public Logger() {
    }
    
    private static Object getResultHolder() {
        try {
            return com.storm.web.service.FuzzerService.getFuzzerResultHolder();
        } catch (Exception e) {
            return null;
        }
    }
    
    public static void logSuccess(String threadName, String url, int statusCode) {
        Object holder = getResultHolder();
        if (holder != null) {
            try {
                java.lang.reflect.Method addMethod = holder.getClass().getMethod("addResult", String.class, String.class, int.class);
                addMethod.invoke(holder, threadName, url, statusCode);
            } catch (Exception e) {
                System.err.println("Failed to add result: " + e.getMessage());
            }
        }
        
        String timestamp = java.time.LocalDateTime.now()
                .format(java.time.format.DateTimeFormatter.ofPattern(TIMESTAMP_FORMAT));
        
        System.out.println("[HIT] " + String.format("[%s] %s | %s --> %d", timestamp, threadName, url, statusCode));
    }
    
    public static void logFailed(String threadName, String url, int statusCode) {
    }
    
    public static void printSummary() {
        Object holder = getResultHolder();
        long successCount = 0;
        long failedCount = 0;
        
        if (holder != null) {
            try {
                java.lang.reflect.Field resultsField = holder.getClass().getField("results");
                @SuppressWarnings("unchecked")
                java.util.List<Object> results = (java.util.List<Object>) resultsField.get(holder);
                if (results != null) {
                    for (Object r : results) {
                        int status = (Integer) r.getClass().getField("statusCode").get(r);
                        if (status >= 200 && status < 400) {
                            successCount++;
                        } else {
                            failedCount++;
                        }
                    }
                }
            } catch (Exception e) {
                // Ignore
            }
        }
        
        System.out.println("\u001B[33m");
        System.out.println("╔══════════════════════════════════════╗");
        System.out.println("║             SCAN SUMMARY             ║");
        System.out.println("╠══════════════════════════════════════╣");
        System.out.println(String.format("║  Hits   : %-4d                       ║", successCount));
        System.out.println(String.format("║  Missed : %-4d                       ║", failedCount));
        System.out.println(String.format("║  Total  : %-4d                       ║", successCount + failedCount));
        System.out.println("╚══════════════════════════════════════╝");
        System.out.println("\u001B[0m");
    }
    
    public static String format(String threadName, String url, int statusCode) {
        return String.format("[%s] %s | %s --> %d",
                java.time.LocalDateTime.now()
                        .format(java.time.format.DateTimeFormatter.ofPattern(TIMESTAMP_FORMAT)),
                threadName, url, statusCode);
    }
    
    public static String colorForStatus(int statusCode) {
        if (statusCode >= 200 && statusCode < 300) {
            return "\u001B[32m";
        } else if (statusCode >= 300 && statusCode < 400) {
            return "\u001B[36m";
        } else if (statusCode >= 400 && statusCode < 500) {
            return "\u001B[31m";
        } else {
            return "\u001B[0m";
        }
    }
}
