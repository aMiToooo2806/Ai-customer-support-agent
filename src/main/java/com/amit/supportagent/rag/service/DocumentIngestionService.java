package com.amit.supportagent.rag.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.InputStreamResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.List;

@Service
public class DocumentIngestionService {

    private final VectorStore vectorStore;

    public DocumentIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public int ingestPdf(InputStream inputStream, String filename) {

        // Step 1: Extract text from PDF
        List<Document> documents = readPdf(inputStream);

        // Step 2: Attach source metadata
        for (Document document : documents) {
            document.getMetadata().put("source", filename);
            document.getMetadata().put("file_type", "pdf");
        }

        // Step 3: Split extracted content into chunks
        List<Document> chunks = splitDocuments(documents);

        // Step 4: Generate embeddings and store chunks
        return storeDocuments(chunks);
    }

    public List<Document> readPdf(InputStream inputStream) {

        InputStreamResource resource =
                new InputStreamResource(inputStream);

        PagePdfDocumentReader pdfReader =
                new PagePdfDocumentReader(resource);

        List<Document> documents = pdfReader.read();

        for (Document document : documents) {
            document.getMetadata().put("source", "uploaded-pdf");
            document.getMetadata().put("file_type", "pdf");
        }

        return documents;
    }

    public List<Document> splitDocuments(List<Document> documents) {

        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(800)
                .withMinChunkSizeChars(350)
                .withMinChunkLengthToEmbed(10)
                .withChunkOverlap(100)
                .build();

        return splitter.apply(documents);
    }

    public int storeDocuments(List<Document> documents) {

        vectorStore.add(documents);

        return documents.size();
    }
}