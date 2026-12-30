package com.amit.supportagent.rag.dto;

public record DocumentUploadResponse(
        String filename,
        int chunksStored,
        String message
) {
}