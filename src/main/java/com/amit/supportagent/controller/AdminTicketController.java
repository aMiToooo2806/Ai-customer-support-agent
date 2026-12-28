package com.amit.supportagent.controller;

import com.amit.supportagent.dto.ticket.TicketResponse;
import com.amit.supportagent.dto.ticket.UpdateTicketStatusRequest;
import com.amit.supportagent.enums.TicketStatus;
import com.amit.supportagent.service.ticket.TicketService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/tickets")
public class AdminTicketController {

    private final TicketService ticketService;

    public AdminTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PatchMapping("/{ticketId}/status")
    public ResponseEntity<TicketResponse> updateTicketStatus(
            @PathVariable Long ticketId,
            @Valid @RequestBody UpdateTicketStatusRequest request) {

        TicketResponse response =
                ticketService.updateTicketStatus(ticketId, request);

        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<Page<TicketResponse>> getAllTickets(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<TicketResponse> tickets =
                ticketService.getAllTickets(page, size);

        return ResponseEntity.ok(tickets);
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<Page<TicketResponse>> getTicketsByStatus(
            @PathVariable TicketStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<TicketResponse> tickets =
                ticketService.getTicketsByStatus(status, page, size);

        return ResponseEntity.ok(tickets);
    }
}