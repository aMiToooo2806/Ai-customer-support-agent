package com.amit.supportagent.controller;

import com.amit.supportagent.dto.customer.CustomerProfileResponse;
import com.amit.supportagent.dto.customer.UpdateCustomerProfileRequest;
import com.amit.supportagent.dto.ticket.CreateTicketRequest;
import com.amit.supportagent.dto.ticket.TicketResponse;
import com.amit.supportagent.security.CurrentUserService;
import com.amit.supportagent.service.customer.CustomerProfileService;
import com.amit.supportagent.service.ticket.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@RequestMapping("/api/v1/customer")
public class CustomerController {

    private final CustomerProfileService customerProfileService;
    private final CurrentUserService currentUserService;
    private final TicketService ticketService;

    public CustomerController(
            CustomerProfileService customerProfileService,
            CurrentUserService currentUserService, TicketService ticketService) {

        this.customerProfileService = customerProfileService;
        this.currentUserService = currentUserService;
        this.ticketService = ticketService;
    }

    @GetMapping("/profile")
    public ResponseEntity<CustomerProfileResponse> getCustomerProfile() {

        // Retrieve the authenticated user's ID from JWT security context.
        Long userId = currentUserService.getCurrentUserId();

        // Fetch the corresponding customer profile.
        CustomerProfileResponse response =
                customerProfileService.getCustomerProfile(userId);

        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile")
    public ResponseEntity<CustomerProfileResponse> updateCustomerProfile(
            @Valid @RequestBody UpdateCustomerProfileRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        CustomerProfileResponse response =
                customerProfileService.updateCustomerProfile(userId, request);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/tickets")
    public ResponseEntity<TicketResponse> createTicket(
            @Valid @RequestBody CreateTicketRequest request) {

        Long userId = currentUserService.getCurrentUserId();

        TicketResponse response =
                ticketService.createTicket(userId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/tickets")
    public ResponseEntity<Page<TicketResponse>> getCustomerTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Long userId = currentUserService.getCurrentUserId();

        Page<TicketResponse> tickets =
                ticketService.getCustomerTickets(userId, page, size);

        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/tickets/{ticketId}")
    public ResponseEntity<TicketResponse> getTicketById(
            @PathVariable Long ticketId) {

        Long userId = currentUserService.getCurrentUserId();

        TicketResponse response =
                ticketService.getTicketById(ticketId, userId);

        return ResponseEntity.ok(response);
    }
}
