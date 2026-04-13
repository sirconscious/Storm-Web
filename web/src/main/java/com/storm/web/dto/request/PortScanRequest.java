package com.storm.web.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class PortScanRequest {
    
    @NotBlank(message = "Host is required")
    private String host;
    
    @NotNull(message = "Start port is required")
    @Min(value = 1, message = "Start port must be at least 1")
    @Max(value = 65535, message = "Start port must be at most 65535")
    private Integer startPort;
    
    @NotNull(message = "End port is required")
    @Min(value = 1, message = "End port must be at least 1")
    @Max(value = 65535, message = "End port must be at most 65535")
    private Integer endPort;
    
    @Min(value = 1, message = "Threads must be at least 1")
    @Max(value = 500, message = "Threads must be at most 500")
    private Integer threads = 100;
    
    @Min(value = 50, message = "Timeout must be at least 50ms")
    @Max(value = 10000, message = "Timeout must be at most 10000ms")
    private Integer timeoutMs = 200;
    
    public PortScanRequest() {
    }
    
    public String getHost() {
        return host;
    }
    
    public void setHost(String host) {
        this.host = host;
    }
    
    public Integer getStartPort() {
        return startPort;
    }
    
    public void setStartPort(Integer startPort) {
        this.startPort = startPort;
    }
    
    public Integer getEndPort() {
        return endPort;
    }
    
    public void setEndPort(Integer endPort) {
        this.endPort = endPort;
    }
    
    public Integer getThreads() {
        return threads;
    }
    
    public void setThreads(Integer threads) {
        this.threads = threads;
    }
    
    public Integer getTimeoutMs() {
        return timeoutMs;
    }
    
    public void setTimeoutMs(Integer timeoutMs) {
        this.timeoutMs = timeoutMs;
    }
}
