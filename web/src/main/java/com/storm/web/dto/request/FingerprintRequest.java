package com.storm.web.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class FingerprintRequest {
    
    @NotBlank(message = "Host is required")
    private String host;
    
    @NotBlank(message = "Ports are required")
    private String ports;
    
    @Min(value = 50, message = "Timeout must be at least 50ms")
    private Integer timeoutMs = 500;
    
    public FingerprintRequest() {
    }
    
    public String getHost() {
        return host;
    }
    
    public void setHost(String host) {
        this.host = host;
    }
    
    public String getPorts() {
        return ports;
    }
    
    public void setPorts(String ports) {
        this.ports = ports;
    }
    
    public Integer getTimeoutMs() {
        return timeoutMs;
    }
    
    public void setTimeoutMs(Integer timeoutMs) {
        this.timeoutMs = timeoutMs;
    }
}
