package com.amit.supportagent.rag.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Service
public class DocumentRetrievalService {

    private static final Logger log =
            LoggerFactory.getLogger(DocumentRetrievalService.class);

    private final VectorStore vectorStore;

    public DocumentRetrievalService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public List<Document> retrieveRelevantDocuments(String query) {

        SearchRequest searchRequest = SearchRequest.builder()
                .query(query)
                .topK(3)
                .similarityThreshold(0.50)
                .build();

        List<Document> documents =
                vectorStore.similaritySearch(searchRequest);

        for (Document document : documents) {
            log.info(
                    "Retrieved document | Source: {} | Similarity Score: {}",
                    document.getMetadata().get("source"),
                    document.getScore()
            );
        }

        return documents;
    }
}