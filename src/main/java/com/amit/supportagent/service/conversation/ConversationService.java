
package com.amit.supportagent.service.conversation;

import com.amit.supportagent.ai.ConversationHistoryMapper;
import com.amit.supportagent.ai.GeminiChatService;
import com.amit.supportagent.dto.ChatResponse;
import com.amit.supportagent.dto.conversation.ConversationResponse;
import com.amit.supportagent.dto.conversation.CreateConversationRequest;
import com.amit.supportagent.dto.conversation.MessageResponse;
import com.amit.supportagent.dto.conversation.SendMessageRequest;
import com.amit.supportagent.dto.ticket.TicketResponse;
import com.amit.supportagent.entity.ChatMessage;
import com.amit.supportagent.entity.Conversation;
import com.amit.supportagent.entity.Customer;
import com.amit.supportagent.enums.ConversationStatus;
import com.amit.supportagent.enums.TicketCreationState;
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
    private final TicketCreationWorkflowService ticketWorkflowService;
    private final TicketConfirmationParser confirmationParser;

    public ConversationService(
            ConversationRepository conversationRepository,
            CustomerRepository customerRepository,
            ChatMessageRepository chatMessageRepository,
            GeminiChatService geminiChatService,
            ConversationMessageService conversationMessageService,
            DocumentRetrievalService documentRetrievalService,
            TicketCreationWorkflowService ticketWorkflowService,
            TicketConfirmationParser confirmationParser) {

        this.conversationRepository = conversationRepository;
        this.customerRepository = customerRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.geminiChatService = geminiChatService;
        this.conversationMessageService = conversationMessageService;
        this.documentRetrievalService = documentRetrievalService;
        this.ticketWorkflowService = ticketWorkflowService;
        this.confirmationParser = confirmationParser;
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

        TicketCreationState currentState =
                ticketWorkflowService.getTicketCreationState(
                        conversationId,
                        userId
                );

        List<ChatMessage> history =
                conversationMessageService.saveUserMessageAndGetHistory(
                        conversationId,
                        userId,
                        request.getContent()
                );

        ChatMessage savedUserMessage = history.get(history.size() - 1);

        // Step 1: Handle customer confirmation.
        if (currentState == TicketCreationState.AWAITING_CONFIRMATION) {

            TicketConfirmationIntent intent =
                    confirmationParser.parse(request.getContent());

            String assistantContent;

            if (intent == TicketConfirmationIntent.CONFIRM) {

                ticketWorkflowService.confirmTicketCreation(
                        conversationId,
                        userId
                );

                assistantContent = """
                    Certainly! Please provide the following details:

                    Subject: A short summary of your issue
                    Description: A detailed explanation of the problem

                    Include relevant error messages and steps
                    you have already tried.
                    """;

            } else if (intent == TicketConfirmationIntent.DECLINE) {

                ticketWorkflowService.declineTicketCreation(
                        conversationId,
                        userId
                );

                assistantContent = """
                    No problem. I will not create a support ticket.
                    Let me know if there is anything else I can help you with.
                    """;

            } else {

                assistantContent = """
                    Would you like me to create a support ticket
                    for this issue?

                    Please reply with Yes or No.
                    """;
            }

            return buildChatResponse(
                    conversationId,
                    userId,
                    savedUserMessage,
                    assistantContent,
                    List.of()
            );
        }

        // Step 2: Collect and validate ticket details.
        if (currentState == TicketCreationState.AWAITING_DETAILS) {

            try {

                TicketCreationState newState =
                        ticketWorkflowService.collectTicketDetails(
                                conversationId,
                                userId,
                                request.getContent()
                        );

                if (newState != TicketCreationState.READY_TO_CREATE) {

                    return buildChatResponse(
                            conversationId,
                            userId,
                            savedUserMessage,
                            "Ticket details could not be collected. "
                                    + "Please provide both Subject and Description.",
                            List.of()
                    );
                }

                // Step 3: Create the ticket using the validated details.
                TicketResponse ticket =
                        ticketWorkflowService.createConfirmedTicket(
                                conversationId,
                                userId
                        );

                // Step 4: Confirm using actual backend response.
                String assistantContent = """
                    Your support ticket has been created successfully!

                    Ticket ID: %s
                    Subject: %s
                    Status: %s

                    Our support team will look into your issue.
                    """.formatted(
                        ticket.getTicketId(),
                        ticket.getSubject(),
                        ticket.getStatus()
                );

                return buildChatResponse(
                        conversationId,
                        userId,
                        savedUserMessage,
                        assistantContent,
                        List.of()
                );

            } catch (IllegalArgumentException exception) {

                String assistantContent = """
                    I need a little more information to prepare
                    your support ticket.

                    Please provide both fields in this format:

                    Subject: A short summary of your issue
                    Description: A detailed explanation

                    Subject must not exceed 200 characters.
                    Description must not exceed 5000 characters.
                    """;

                return buildChatResponse(
                        conversationId,
                        userId,
                        savedUserMessage,
                        assistantContent,
                        List.of()
                );
            }
        }

        // Step 5: Existing Gemini and RAG flow.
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
                        conversationId,
                        conversationHistory,
                        retrievedContext
                );

        List<String> sources = relevantDocuments.stream()
                .map(document ->
                        (String) document.getMetadata().get("source"))
                .filter(source -> source != null && !source.isBlank())
                .filter(source ->
                        assistantContent.toLowerCase()
                                .contains(source.toLowerCase()))
                .distinct()
                .toList();

        return buildChatResponse(
                conversationId,
                userId,
                savedUserMessage,
                assistantContent,
                sources
        );
    }


    private ChatResponse buildChatResponse(
            Long conversationId,
            Long userId,
            ChatMessage savedUserMessage,
            String assistantContent,
            List<String> sources) {

        ChatMessage savedAssistantMessage =
                conversationMessageService.saveAssistantMessage(
                        conversationId,
                        userId,
                        assistantContent
                );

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
