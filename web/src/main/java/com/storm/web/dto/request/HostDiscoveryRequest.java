package com.storm.web.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class HostDiscoveryRequest {
    
    @NotBlank(message = "Target is required")
    private String target;
    
    @Min(value = 1, message = "Threads must be at least 1")
    private Integer threads = 10;
    
    @Min(value = 50, message = "Timeout must be at least 50ms")
    private Integer timeoutMs = 200;
    
    public HostDiscoveryRequest() {
    }
    
    public String getTarget() {
        return target;
    }
    
    public void setTarget(String target) {
        this.target = target;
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
