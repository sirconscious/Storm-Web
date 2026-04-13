package com.storm.web.exception;

public class ScanNotFoundException extends RuntimeException {
    
    public ScanNotFoundException(Long id) {
        super("Scan not found with id: " + id);
    }
    
    public ScanNotFoundException(String message) {
        super(message);
    }
}
