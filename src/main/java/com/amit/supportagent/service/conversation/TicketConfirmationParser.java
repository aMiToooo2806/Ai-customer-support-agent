
package com.amit.supportagent.service.conversation;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

@Component
public class TicketConfirmationParser {

    private static final Set<String> AFFIRMATIVE_RESPONSES = Set.of(
            "yes",
            "yes please",
            "yes, please",
            "yeah",
            "yep",
            "sure",
            "go ahead",
            "please do",
            "create a ticket",
            "create one",
            "i want to create a ticket"
    );

    private static final Set<String> NEGATIVE_RESPONSES = Set.of(
            "no",
            "no thanks",
            "no thank you",
            "no, thanks",
            "no need",
            "not now",
            "maybe later",
            "don't create a ticket",
            "do not create a ticket",
            "i don't want a ticket"
    );

    public TicketConfirmationIntent parse(String message) {

        if (message == null || message.isBlank()) {
            return TicketConfirmationIntent.UNCLEAR;
        }

        String normalized = message
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[.!?]+$", "")
                .trim();

        if (AFFIRMATIVE_RESPONSES.contains(normalized)) {
            return TicketConfirmationIntent.CONFIRM;
        }

        if (NEGATIVE_RESPONSES.contains(normalized)) {
            return TicketConfirmationIntent.DECLINE;
        }

        return TicketConfirmationIntent.UNCLEAR;
    }
}
