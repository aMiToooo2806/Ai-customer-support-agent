package com.amit.supportagent.controller;

import com.amit.supportagent.dto.conversation.ConversationResponse;
import com.amit.supportagent.dto.conversation.CreateConversationRequest;
import com.amit.supportagent.dto.conversation.MessageResponse;
import com.amit.supportagent.dto.conversation.SendMessageRequest;
import com.amit.supportagent.security.CurrentUserService;
import com.amit.supportagent.service.conversation.ConversationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customer/conversations")
public class ConversationController {

    private final ConversationService conversationService;
    private final CurrentUserService currentUserService;

    public ConversationController(
            ConversationService conversationService,
            CurrentUserService currentUserService) {
        this.conversationService = conversationService;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    public ResponseEntity<ConversationResponse> createConversation(
            @Valid @RequestBody CreateConversationRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        ConversationResponse response =
                conversationService.createConversation(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    @GetMapping
    public ResponseEntity<Page<ConversationResponse>> getCustomerConversations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Long userId = currentUserService.getCurrentUserId();

        Page<ConversationResponse> conversations =
                conversationService.getCustomerConversations(userId, page, size);

        return ResponseEntity.ok(conversations);
    }

    @GetMapping("/{conversationId}")
    public ResponseEntity<ConversationResponse> getConversationById(
            @PathVariable Long conversationId) {

        Long userId = currentUserService.getCurrentUserId();

        ConversationResponse response =
                conversationService.getConversationById(conversationId, userId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/{conversationId}/messages")
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable Long conversationId,
            @Valid @RequestBody SendMessageRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        MessageResponse response = conversationService.sendMessage(
                conversationId,
                userId,
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{conversationId}/messages")
    public ResponseEntity<Page<MessageResponse>> getConversationMessages(
            @PathVariable Long conversationId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Long userId = currentUserService.getCurrentUserId();

        Page<MessageResponse> messages =
                conversationService.getConversationMessages(
                        conversationId, userId, page, size);

        return ResponseEntity.ok(messages);
    }

    @PatchMapping("/{conversationId}/close")
    public ResponseEntity<ConversationResponse> closeConversation(
            @PathVariable Long conversationId) {

        Long userId = currentUserService.getCurrentUserId();

        ConversationResponse response =
                conversationService.closeConversation(conversationId, userId);

        return ResponseEntity.ok(response);
    }
}