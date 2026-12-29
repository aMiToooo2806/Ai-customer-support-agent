package com.amit.supportagent.service.conversation;

import com.amit.supportagent.dto.conversation.ConversationResponse;
import com.amit.supportagent.dto.conversation.CreateConversationRequest;
import com.amit.supportagent.dto.conversation.MessageResponse;
import com.amit.supportagent.dto.conversation.SendMessageRequest;
import com.amit.supportagent.entity.ChatMessage;
import com.amit.supportagent.entity.Conversation;
import com.amit.supportagent.entity.Customer;
import com.amit.supportagent.enums.ConversationStatus;
import com.amit.supportagent.enums.MessageRole;
import com.amit.supportagent.exception.ResourceNotFoundException;
import com.amit.supportagent.repository.ChatMessageRepository;
import com.amit.supportagent.repository.ConversationRepository;
import com.amit.supportagent.repository.CustomerRepository;
import com.amit.supportagent.util.PaginationValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final CustomerRepository customerRepository;
    private final ChatMessageRepository chatMessageRepository;

    public ConversationService(
            ConversationRepository conversationRepository,
            CustomerRepository customerRepository, ChatMessageRepository chatMessageRepository) {
        this.conversationRepository = conversationRepository;
        this.customerRepository = customerRepository;
        this.chatMessageRepository = chatMessageRepository;
    }

    @Transactional
    public ConversationResponse createConversation(
            Long userId,
            CreateConversationRequest request) {

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer profile not found"));

        Conversation conversation = new Conversation();
        conversation.setCustomer(customer);

        String title = request.getTitle();

        conversation.setTitle(
                title == null || title.isBlank()
                        ? "New Conversation"
                        : title.trim()
        );

        Conversation savedConversation =
                conversationRepository.save(conversation);

        return new ConversationResponse(
                savedConversation.getId(),
                savedConversation.getTitle(),
                savedConversation.getStatus(),
                savedConversation.getCreatedAt(),
                savedConversation.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Page<ConversationResponse> getCustomerConversations(
            Long userId,
            int page,
            int size) {

        PaginationValidator.validate(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "updatedAt")
        );

        return conversationRepository
                .findByCustomerUserId(userId, pageable)
                .map(conversation -> new ConversationResponse(
                        conversation.getId(),
                        conversation.getTitle(),
                        conversation.getStatus(),
                        conversation.getCreatedAt(),
                        conversation.getUpdatedAt()
                ));
    }

    @Transactional(readOnly = true)
    public ConversationResponse getConversationById(
            Long conversationId,
            Long userId) {

        Conversation conversation = conversationRepository
                .findByIdAndCustomerUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Conversation not found"));

        return new ConversationResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getStatus(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }
    @Transactional
    public MessageResponse sendMessage(
            Long conversationId,
            Long userId,
            SendMessageRequest request) {

        Conversation conversation = conversationRepository
                .findByIdAndCustomerUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Conversation not found"));

        ChatMessage message = new ChatMessage();
        message.setConversation(conversation);
        message.setRole(MessageRole.USER);
        message.setContent(request.getContent());

        ChatMessage savedMessage = chatMessageRepository.save(message);
        conversation.setUpdatedAt(LocalDateTime.now());

        return new MessageResponse(
                savedMessage.getId(),
                conversation.getId(),
                savedMessage.getRole(),
                savedMessage.getContent(),
                savedMessage.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Page<MessageResponse> getConversationMessages(
            Long conversationId,
            Long userId,
            int page,
            int size) {

        PaginationValidator.validate(page, size);

        // Verify that the conversation belongs to the authenticated customer.
        Conversation conversation = conversationRepository
                .findByIdAndCustomerUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Conversation not found"));

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "createdAt")
        );

        return chatMessageRepository
                .findByConversationIdOrderByCreatedAtAsc(
                        conversation.getId(), pageable)
                .map(message -> new MessageResponse(
                        message.getId(),
                        conversation.getId(),
                        message.getRole(),
                        message.getContent(),
                        message.getCreatedAt()
                ));
    }

    @Transactional
    public ConversationResponse closeConversation(
            Long conversationId,
            Long userId) {

        Conversation conversation = conversationRepository
                .findByIdAndCustomerUserId(conversationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Conversation not found"));

        conversation.setStatus(ConversationStatus.CLOSED);

        return new ConversationResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getStatus(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }
}