
package com.amit.supportagent.service.conversation;

import com.amit.supportagent.entity.ChatMessage;
import com.amit.supportagent.entity.Conversation;
import com.amit.supportagent.enums.MessageRole;
import com.amit.supportagent.repository.ChatMessageRepository;
import com.amit.supportagent.repository.ConversationRepository;
import com.amit.supportagent.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class ConversationMessageService {

    private final ConversationRepository conversationRepository;
    private final ChatMessageRepository chatMessageRepository;

    public ConversationMessageService(
            ConversationRepository conversationRepository,
            ChatMessageRepository chatMessageRepository) {
        this.conversationRepository = conversationRepository;
        this.chatMessageRepository = chatMessageRepository;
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

        if (conversation.getStatus() !=
                com.amit.supportagent.enums.ConversationStatus.ACTIVE) {
            throw new IllegalStateException("Conversation is not active");
        }

        ChatMessage userMessage = new ChatMessage();
        userMessage.setConversation(conversation);
        userMessage.setRole(MessageRole.USER);
        userMessage.setContent(content);

        chatMessageRepository.save(userMessage);

        conversation.setUpdatedAt(LocalDateTime.now());

        List<ChatMessage> history =
                chatMessageRepository
                        .findTop20ByConversationIdOrderByCreatedAtDesc(
                                conversationId);

        Collections.reverse(history);

        return history;
    }

    @Transactional
    public ChatMessage saveAssistantMessage(
            Long conversationId,
            String content) {

        Conversation conversation = conversationRepository
                .findById(conversationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Conversation not found"));

        ChatMessage assistantMessage = new ChatMessage();
        assistantMessage.setConversation(conversation);
        assistantMessage.setRole(MessageRole.ASSISTANT);
        assistantMessage.setContent(content);

        conversation.setUpdatedAt(LocalDateTime.now());

        return chatMessageRepository.save(assistantMessage);
    }
}
