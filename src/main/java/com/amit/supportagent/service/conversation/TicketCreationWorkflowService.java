
package com.amit.supportagent.service.conversation;

import com.amit.supportagent.dto.ticket.CreateTicketRequest;
import com.amit.supportagent.dto.ticket.TicketResponse;
import com.amit.supportagent.entity.Conversation;
import com.amit.supportagent.enums.TicketCreationState;
import com.amit.supportagent.exception.ResourceNotFoundException;
import com.amit.supportagent.repository.ConversationRepository;
import com.amit.supportagent.service.ticket.TicketService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketCreationWorkflowService {

    private final ConversationRepository conversationRepository;
    private final TicketService ticketService;

    public TicketCreationWorkflowService(
            ConversationRepository conversationRepository,
            TicketService ticketService) {

        this.conversationRepository = conversationRepository;
        this.ticketService = ticketService;
    }

    @Transactional(readOnly = true)
    public TicketCreationState getTicketCreationState(
            Long conversationId,
            Long userId) {

        Conversation conversation =
                getCustomerConversation(conversationId, userId);

        return conversation.getTicketCreationState();
    }

    @Transactional
    public TicketCreationState requestTicketCreation(
            Long conversationId,
            Long userId) {

        Conversation conversation =
                getCustomerConversation(conversationId, userId);

        if (conversation.getTicketCreationState()
                != TicketCreationState.NONE) {
            return conversation.getTicketCreationState();
        }

        conversation.setTicketCreationState(
                TicketCreationState.AWAITING_CONFIRMATION);

        return conversation.getTicketCreationState();
    }

    @Transactional
    public TicketCreationState confirmTicketCreation(
            Long conversationId,
            Long userId) {

        Conversation conversation =
                getCustomerConversation(conversationId, userId);

        if (conversation.getTicketCreationState()
                != TicketCreationState.AWAITING_CONFIRMATION) {
            return conversation.getTicketCreationState();
        }

        conversation.setTicketCreationState(
                TicketCreationState.AWAITING_DETAILS);

        return conversation.getTicketCreationState();
    }

    @Transactional
    public TicketCreationState declineTicketCreation(
            Long conversationId,
            Long userId) {

        Conversation conversation =
                getCustomerConversation(conversationId, userId);

        if (conversation.getTicketCreationState()
                != TicketCreationState.AWAITING_CONFIRMATION) {
            return conversation.getTicketCreationState();
        }

        clearPendingTicketDetails(conversation);

        conversation.setTicketCreationState(TicketCreationState.NONE);

        return conversation.getTicketCreationState();
    }

    @Transactional
    public TicketCreationState collectTicketDetails(
            Long conversationId,
            Long userId,
            String customerMessage) {

        Conversation conversation =
                getCustomerConversation(conversationId, userId);

        if (conversation.getTicketCreationState()
                != TicketCreationState.AWAITING_DETAILS) {
            return conversation.getTicketCreationState();
        }

        if (customerMessage == null || customerMessage.isBlank()) {
            throw new IllegalArgumentException(
                    "Ticket details cannot be empty.");
        }

        String subject = extractField(customerMessage, "Subject:");
        String description = extractField(customerMessage, "Description:");

        if (subject == null || subject.isBlank()) {
            throw new IllegalArgumentException(
                    "Please provide a ticket subject.");
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Please provide a ticket description.");
        }

        subject = subject.trim();
        description = description.trim();

        if (subject.length() > 200) {
            throw new IllegalArgumentException(
                    "Ticket subject cannot exceed 200 characters.");
        }

        if (description.length() > 5000) {
            throw new IllegalArgumentException(
                    "Ticket description cannot exceed 5000 characters.");
        }

        conversation.setPendingTicketSubject(subject);
        conversation.setPendingTicketDescription(description);

        conversation.setTicketCreationState(
                TicketCreationState.READY_TO_CREATE);

        return conversation.getTicketCreationState();
    }

    @Transactional
    public TicketResponse createConfirmedTicket(
            Long conversationId,
            Long userId) {

        Conversation conversation =
                getCustomerConversation(conversationId, userId);

        if (conversation.getTicketCreationState()
                != TicketCreationState.READY_TO_CREATE) {

            throw new IllegalStateException(
                    "Ticket creation is not ready or has not been confirmed.");
        }

        String subject = conversation.getPendingTicketSubject();
        String description = conversation.getPendingTicketDescription();

        if (subject == null || subject.isBlank()
                || description == null || description.isBlank()) {

            throw new IllegalStateException(
                    "Valid ticket details are not available.");
        }

        CreateTicketRequest request = new CreateTicketRequest();
        request.setSubject(subject);
        request.setDescription(description);

        TicketResponse ticketResponse =
                ticketService.createTicket(userId, request);

        // Reset workflow after successful ticket creation.
        clearPendingTicketDetails(conversation);
        conversation.setTicketCreationState(TicketCreationState.NONE);

        return ticketResponse;
    }

    private String extractField(String message, String fieldName) {

        String[] lines = message.split("\\R");

        for (String line : lines) {
            if (line.regionMatches(
                    true, 0, fieldName, 0, fieldName.length())) {

                return line.substring(fieldName.length()).trim();
            }
        }

        return null;
    }

    private void clearPendingTicketDetails(Conversation conversation) {

        conversation.setPendingTicketSubject(null);
        conversation.setPendingTicketDescription(null);
    }

    private Conversation getCustomerConversation(
            Long conversationId,
            Long userId) {

        return conversationRepository
                .findByIdAndCustomerUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Conversation not found"));
    }
}
