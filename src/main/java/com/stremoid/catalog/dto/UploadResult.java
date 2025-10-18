package com.streamoid.catalog.dto;

import java.util.List;

/**
 * Data Transfer Object (DTO) for the response of the /upload API.
 */
public class UploadResult {
    private final int stored;
    private final List<String> failed; // List of failed SKUs or row summaries

    public UploadResult(int stored, List<String> failed) {
        this.stored = stored;
        this.failed = failed;
    }

    // Getters

    public int getStored() {
        return stored;
    }

    public List<String> getFailed() {
        return failed;
    }
}