
package com.amit.supportagent.ai.tools;

import com.amit.supportagent.dto.customer.CustomerProfileResponse;
import com.amit.supportagent.dto.ticket.TicketResponse;
import com.amit.supportagent.security.CurrentUserService;
import com.amit.supportagent.service.customer.CustomerProfileService;
import com.amit.supportagent.service.ticket.TicketService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CustomerSupportTools {

    private final CustomerProfileService customerProfileService;
    private final CurrentUserService currentUserService;
    private final TicketService ticketService;

    public CustomerSupportTools(
            CustomerProfileService customerProfileService,
            CurrentUserService currentUserService,
            TicketService ticketService) {

        this.customerProfileService = customerProfileService;
        this.currentUserService = currentUserService;
        this.ticketService = ticketService;
    }

    @Tool(description = """
            Retrieve the profile details of the currently authenticated customer.
            Use this tool when the customer asks about their registered name,
            email address, or phone number.
            Do not request or accept a user ID from the customer.
            """)
    public CustomerProfileResponse getCustomerDetails() {

        Long userId = currentUserService.getCurrentUserId();

        return customerProfileService.getCustomerProfile(userId);
    }

    @Tool(description = """
            Retrieve the status and details of a specific support ticket
            belonging to the currently authenticated customer.
            The customer must provide their ticket ID.
            Never retrieve tickets belonging to another customer.
            """)
    public TicketResponse getTicketStatus(Long ticketId) {

        Long userId = currentUserService.getCurrentUserId();

        return ticketService.getTicketById(ticketId, userId);
    }

    @Tool(description = """
            Retrieve the latest support tickets belonging to the
            currently authenticated customer.
            Use this tool when the customer asks to see their tickets,
            list their tickets, or check their recent support requests.
            Returns up to 10 most recently created tickets.
            Do not request or accept a user ID from the customer.
            """)
    public List<TicketResponse> getCustomerTickets() {

        Long userId = currentUserService.getCurrentUserId();

        return ticketService.getCustomerTickets(userId, 0, 10)
                .getContent();
    }
}
