
package com.amit.supportagent.ai;

import com.amit.supportagent.entity.ChatMessage;
import com.amit.supportagent.enums.MessageRole;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;

import java.util.List;

public class ConversationHistoryMapper {

    public static List<Message> toSpringAiMessages(
            List<ChatMessage> chatMessages) {

        return chatMessages.stream()
                .map(message -> switch (message.getRole()) {
                    case USER -> new UserMessage(message.getContent());
                    case ASSISTANT -> new AssistantMessage(message.getContent());
                    case SYSTEM -> new SystemMessage(message.getContent());
                    case TOOL -> throw new IllegalArgumentException(
                            "Tool messages are not supported yet");
                })
                .map(message -> (Message) message)
                .toList();
    }
}
