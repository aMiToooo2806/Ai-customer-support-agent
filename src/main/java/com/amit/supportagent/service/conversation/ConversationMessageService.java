
package com.amit.supportagent.service.conversation;

import com.amit.supportagent.entity.ChatMessage;
import com.amit.supportagent.entity.Conversation;
import com.amit.supportagent.enums.MessageRole;
import com.amit.supportagent.enums.ConversationStatus;
import com.amit.supportagent.exception.ResourceNotFoundException;
import com.amit.supportagent.repository.ChatMessageRepository;
import com.amit.supportagent.repository.ConversationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class ConversationMessageService {

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final int maxMessages;

    public ConversationMessageService(
            ConversationRepository conversationRepository,
            ChatMessageRepository chatMessageRepository,
            @Value("${app.ai.memory.max-messages:20}") int maxMessages) {

        if (maxMessages < 1) {
            throw new IllegalArgumentException(
                    "Maximum conversation messages must be at least 1");
        }

        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.maxMessages = maxMessages;
    }

    @Transactional
    public List<ChatMessage> saveUserMessageAndGetHistory(
            Long conversationId,
            Long userId,
            String content) {

        Conversation conversation = conversationRepository
                .findByIdAndCustomerUserId(conversationId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Conversation not found"));

        if (conversation.getStatus() != ConversationStatus.ACTIVE) {
            throw new IllegalStateException("Conversation is not active");
        }

        ChatMessage userMessage = new ChatMessage();
        userMessage.setConversation(conversation);
        userMessage.setRole(MessageRole.USER);
        userMessage.setContent(content);

        chatMessageRepository.save(userMessage);

        conversation.setUpdatedAt(LocalDateTime.now());

        PageRequest pageRequest = PageRequest.of(
                0,
                maxMessages,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        List<ChatMessage> history =
                chatMessageRepository.findByConversationId(
                        conversationId,
                        pageRequest
                );

        // Reverse to chronological order.
        Collections.reverse(history);

        // Avoid starting the context with an orphaned assistant response.
        if (!history.isEmpty()
                && history.get(0).getRole() == MessageRole.ASSISTANT) {
            history.remove(0);
        }

        return history;
    }

    @Transactional
    public ChatMessage saveAssistantMessage(
            Long conversationId,
            Long userId,
            String content) {

        Conversation conversation = conversationRepository
                .findByIdAndCustomerUserId(conversationId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Conversation not found"));

        if (conversation.getStatus() != ConversationStatus.ACTIVE) {
            throw new IllegalStateException("Conversation is not active");
        }

        ChatMessage assistantMessage = new ChatMessage();
        assistantMessage.setConversation(conversation);
        assistantMessage.setRole(MessageRole.ASSISTANT);
        assistantMessage.setContent(content);

        conversation.setUpdatedAt(LocalDateTime.now());

        return chatMessageRepository.save(assistantMessage);
    }
}
