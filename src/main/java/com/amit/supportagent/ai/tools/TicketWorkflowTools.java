
package com.amit.supportagent.ai.tools;

import com.amit.supportagent.dto.ticket.TicketResponse;
import com.amit.supportagent.enums.TicketCreationState;
import com.amit.supportagent.security.CurrentUserService;
import com.amit.supportagent.service.conversation.TicketCreationWorkflowService;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class TicketWorkflowTools {

    private final TicketCreationWorkflowService workflowService;
    private final CurrentUserService currentUserService;

    public TicketWorkflowTools(
            TicketCreationWorkflowService workflowService,
            CurrentUserService currentUserService) {

        this.workflowService = workflowService;
        this.currentUserService = currentUserService;
    }

    @Tool(description = """
            Start the support ticket creation confirmation process
            for the current customer's active conversation.

            Call this only when the customer has described a problem
            that may require further support.

            This tool only starts the confirmation process.
            It does not create a support ticket.
            """)
    public String requestTicketCreation(ToolContext toolContext) {

        Long conversationId = getConversationId(toolContext);
        Long userId = currentUserService.getCurrentUserId();

        TicketCreationState state =
                workflowService.requestTicketCreation(
                        conversationId,
                        userId
                );

        if (state == TicketCreationState.AWAITING_CONFIRMATION) {
            return """
                    Ticket creation confirmation is pending.
                    Ask the customer whether they want to create a ticket.
                    """;
        }

        return "A ticket creation workflow is already in progress. "
                + "Current state: " + state;
    }

    @Tool(description = """
            Create the support ticket after the customer has explicitly
            confirmed ticket creation and provided valid ticket details.

            Call this tool only when the workflow is ready to create
            the ticket.

            The backend verifies the workflow state, customer ownership,
            and retrieves the previously stored ticket details.

            Do not provide customer IDs or ticket details as arguments.
            """)
    public String createConfirmedSupportTicket(ToolContext toolContext) {

        Long conversationId = getConversationId(toolContext);
        Long userId = currentUserService.getCurrentUserId();

        TicketResponse ticket =
                workflowService.createConfirmedTicket(
                        conversationId,
                        userId
                );

        return """
                Support ticket created successfully.

                Ticket ID: %s
                Subject: %s
                Status: %s
                """.formatted(
                ticket.getTicketId(),
                ticket.getSubject(),
                ticket.getStatus()
        );
    }

    private Long getConversationId(ToolContext toolContext) {

        Object conversationIdValue =
                toolContext.getContext().get("conversationId");

        if (!(conversationIdValue instanceof Long conversationId)) {
            throw new IllegalStateException(
                    "Conversation ID is missing from the tool context."
            );
        }

        return conversationId;
    }
}
