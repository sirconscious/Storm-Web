package com.storm.web.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class FuzzRequest {
    
    @NotBlank(message = "Target is required")
    private String target;
    
    private String wordlist = "common.txt";
    
    @Min(value = 1, message = "Threads must be at least 1")
    private Integer threads = 10;
    
    public FuzzRequest() {
    }
    
    public String getTarget() {
        return target;
    }
    
    public void setTarget(String target) {
        this.target = target;
    }
    
    public String getWordlist() {
        return wordlist;
    }
    
    public void setWordlist(String wordlist) {
        this.wordlist = wordlist;
    }
    
    public Integer getThreads() {
        return threads;
    }
    
    public void setThreads(Integer threads) {
        this.threads = threads;
    }
}
