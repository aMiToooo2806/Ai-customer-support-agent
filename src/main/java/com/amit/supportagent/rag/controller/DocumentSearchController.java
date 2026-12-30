package com.amit.supportagent.rag.controller;

import com.amit.supportagent.rag.dto.DocumentSearchRequest;
import com.amit.supportagent.rag.dto.DocumentSearchResponse;
import com.amit.supportagent.rag.service.DocumentRetrievalService;
import jakarta.validation.Valid;
import org.springframework.ai.document.Document;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/documents")
public class DocumentSearchController {

    private final DocumentRetrievalService retrievalService;

    public DocumentSearchController(
            DocumentRetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @PostMapping("/search")
    public List<DocumentSearchResponse> searchDocuments(
            @Valid @RequestBody DocumentSearchRequest request) {

        List<Document> documents =
                retrievalService.retrieveRelevantDocuments(
                        request.query()
                );

        return documents.stream()
                .map(document -> new DocumentSearchResponse(
                        document.getText(),
                        (String) document.getMetadata().get("source"),
                        (String) document.getMetadata().get("file_type")
                ))
                .toList();
    }
}