
package com.amit.supportagent.service.conversation;

import com.amit.supportagent.ai.ConversationHistoryMapper;
import com.amit.supportagent.ai.GeminiChatService;
import com.amit.supportagent.dto.ChatResponse;
import com.amit.supportagent.dto.conversation.ConversationResponse;
import com.amit.supportagent.dto.conversation.CreateConversationRequest;
import com.amit.supportagent.dto.conversation.MessageResponse;
import com.amit.supportagent.dto.conversation.SendMessageRequest;
import com.amit.supportagent.entity.ChatMessage;
import com.amit.supportagent.entity.Conversation;
import com.amit.supportagent.entity.Customer;
import com.amit.supportagent.enums.ConversationStatus;
import com.amit.supportagent.exception.ResourceNotFoundException;
import com.amit.supportagent.rag.service.DocumentRetrievalService;
import com.amit.supportagent.repository.ChatMessageRepository;
import com.amit.supportagent.repository.ConversationRepository;
import com.amit.supportagent.repository.CustomerRepository;
import com.amit.supportagent.util.PaginationValidator;
import org.springframework.ai.document.Document;
import org.springframework.ai.chat.messages.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final CustomerRepository customerRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final GeminiChatService geminiChatService;
    private final ConversationMessageService conversationMessageService;
    private final DocumentRetrievalService documentRetrievalService;

    public ConversationService(
            ConversationRepository conversationRepository,
            CustomerRepository customerRepository,
            ChatMessageRepository chatMessageRepository,
            GeminiChatService geminiChatService,
            ConversationMessageService conversationMessageService,
            DocumentRetrievalService documentRetrievalService) {

        this.conversationRepository = conversationRepository;
        this.customerRepository = customerRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.geminiChatService = geminiChatService;
        this.conversationMessageService = conversationMessageService;
        this.documentRetrievalService = documentRetrievalService;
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

    public ChatResponse sendMessage(
            Long conversationId,
            Long userId,
            SendMessageRequest request) {

        List<ChatMessage> history =
                conversationMessageService.saveUserMessageAndGetHistory(
                        conversationId,
                        userId,
                        request.getContent());

        List<Message> conversationHistory =
                ConversationHistoryMapper.toSpringAiMessages(history);

        List<Document> relevantDocuments =
                documentRetrievalService.retrieveRelevantDocuments(
                        request.getContent()
                );

        String retrievedContext = relevantDocuments.stream()
                .map(document -> {
                    String source =
                            (String) document.getMetadata().get("source");

                    return """
                            Source: %s
                            Content:
                            %s
                            """.formatted(source, document.getText());
                })
                .collect(java.util.stream.Collectors.joining("\n\n"));

        if (retrievedContext.isBlank()) {
            retrievedContext = """
                    No relevant company documents were found.
                    Do not invent company-specific information.
                    Inform the customer that the available knowledge base
                    does not contain enough information to answer.
                    """;
        }

        String assistantContent =
                geminiChatService.generateResponse(
                        conversationHistory,
                        retrievedContext
                );

        ChatMessage savedAssistantMessage =
                conversationMessageService.saveAssistantMessage(
                        conversationId,
                        userId,
                        assistantContent
                );

        ChatMessage savedUserMessage = history.get(history.size() - 1);

        MessageResponse userResponse = new MessageResponse(
                savedUserMessage.getId(),
                conversationId,
                savedUserMessage.getRole(),
                savedUserMessage.getContent(),
                savedUserMessage.getCreatedAt()
        );

        MessageResponse assistantResponse = new MessageResponse(
                savedAssistantMessage.getId(),
                conversationId,
                savedAssistantMessage.getRole(),
                savedAssistantMessage.getContent(),
                savedAssistantMessage.getCreatedAt()
        );

        // Return only filenames explicitly cited by the assistant.
        List<String> sources = relevantDocuments.stream()
                .map(document ->
                        (String) document.getMetadata().get("source"))
                .filter(source -> source != null && !source.isBlank())
                .filter(source ->
                        assistantContent.toLowerCase()
                                .contains(source.toLowerCase()))
                .distinct()
                .toList();

        return new ChatResponse(
                userResponse,
                assistantResponse,
                sources
        );
    }

    @Transactional(readOnly = true)
    public Page<MessageResponse> getConversationMessages(
            Long conversationId,
            Long userId,
            int page,
            int size) {

        PaginationValidator.validate(page, size);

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
