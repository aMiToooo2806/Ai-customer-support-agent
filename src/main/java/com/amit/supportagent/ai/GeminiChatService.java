
package com.amit.supportagent.ai;

import com.amit.supportagent.exception.AiServiceException;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GeminiChatService {

    private final ChatClient chatClient;

    public GeminiChatService(ChatClient chatClient) {
        this.chatClient = chatClient;
    }


    public String generateResponse(List<Message> conversationHistory) {
        try {
            return chatClient.prompt()
                    .system(SupportAgentPrompt.SYSTEM_PROMPT)
                    .messages(conversationHistory)
                    .call()
                    .content();

        } catch (Exception ex) {
            throw new AiServiceException(
                    "Unable to generate an AI response at the moment.",
                    ex
            );
        }
    }

}
