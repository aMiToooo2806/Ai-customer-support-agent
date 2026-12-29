package com.amit.supportagent.dto.conversation;

import com.amit.supportagent.enums.MessageRole;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class MessageResponse {

    private Long messageId;
    private Long conversationId;
    private MessageRole role;
    private String content;
    private LocalDateTime createdAt;
}