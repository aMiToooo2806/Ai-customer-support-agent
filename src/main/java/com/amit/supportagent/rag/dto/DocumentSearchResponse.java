package com.amit.supportagent.rag.dto;

public record DocumentSearchResponse(
        String content,
        String source,
        String fileType
) {
}