
package com.amit.supportagent.rag.controller;

import com.amit.supportagent.rag.dto.DocumentUploadResponse;
import com.amit.supportagent.rag.service.DocumentIngestionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/admin/documents")
public class DocumentUploadController {

    private final DocumentIngestionService documentIngestionService;
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB

    public DocumentUploadController(
            DocumentIngestionService documentIngestionService) {
        this.documentIngestionService = documentIngestionService;
    }

    private boolean isValidPdf(MultipartFile file) throws IOException {

        byte[] header = new byte[5];

        try (var inputStream = file.getInputStream()) {
            int bytesRead = inputStream.read(header);

            return bytesRead == 5
                    && header[0] == '%'
                    && header[1] == 'P'
                    && header[2] == 'D'
                    && header[3] == 'F'
                    && header[4] == '-';
        }
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentUploadResponse uploadDocument(
            @RequestParam("file") MultipartFile file) throws IOException {

        // Validate empty file
        if (file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Uploaded file cannot be empty."
            );
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "File size cannot exceed 10 MB."
            );
        }

        // Validate file extension
        String filename = file.getOriginalFilename();

        if (filename == null ||
                !filename.toLowerCase().endsWith(".pdf")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only PDF files are supported."
            );
        }

        // Validate actual PDF content
        if (!isValidPdf(file)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid PDF file. Please upload a valid PDF document."
            );
        }

        // Process uploaded PDF
        int chunksStored;

        try (var inputStream = file.getInputStream()) {
            chunksStored = documentIngestionService.ingestPdf(
                    inputStream,
                    filename
            );
        }

        // Return upload response
        return new DocumentUploadResponse(
                filename,
                chunksStored,
                "Document uploaded and processed successfully."
        );
    }
}
