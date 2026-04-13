package com.storm.web.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class ReconRequest {
    
    private String webTarget;
    private String networkTarget;
    private String wordlist = "common.txt";
    private String subdomainsWordlist = "subdomains.txt";
    
    @Min(value = 1, message = "Threads must be at least 1")
    private Integer threads = 10;
    
    @Min(value = 50, message = "Timeout must be at least 50ms")
    private Integer timeoutMs = 200;
    
    public ReconRequest() {
    }
    
    public String getWebTarget() {
        return webTarget;
    }
    
    public void setWebTarget(String webTarget) {
        this.webTarget = webTarget;
    }
    
    public String getNetworkTarget() {
        return networkTarget;
    }
    
    public void setNetworkTarget(String networkTarget) {
        this.networkTarget = networkTarget;
    }
    
    public String getWordlist() {
        return wordlist;
    }
    
    public void setWordlist(String wordlist) {
        this.wordlist = wordlist;
    }
    
    public String getSubdomainsWordlist() {
        return subdomainsWordlist;
    }
    
    public void setSubdomainsWordlist(String subdomainsWordlist) {
        this.subdomainsWordlist = subdomainsWordlist;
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
