
package com.amit.supportagent.dto;

import com.amit.supportagent.dto.conversation.MessageResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class ChatResponse {

    private MessageResponse userMessage;

    private MessageResponse assistantMessage;

    private List<String> sources;
}
