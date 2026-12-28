package com.amit.supportagent.service.ticket;

import com.amit.supportagent.dto.ticket.CreateTicketRequest;
import com.amit.supportagent.dto.ticket.TicketResponse;
import com.amit.supportagent.dto.ticket.UpdateTicketStatusRequest;
import com.amit.supportagent.entity.Customer;
import com.amit.supportagent.entity.SupportTicket;
import com.amit.supportagent.enums.TicketStatus;
import com.amit.supportagent.exception.ResourceNotFoundException;
import com.amit.supportagent.repository.CustomerRepository;
import com.amit.supportagent.repository.SupportTicketRepository;
import com.amit.supportagent.util.PaginationValidator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {

    private final CustomerRepository customerRepository;
    private final SupportTicketRepository ticketRepository;

    public TicketService(CustomerRepository customerRepository,
                         SupportTicketRepository ticketRepository) {
        this.customerRepository = customerRepository;
        this.ticketRepository = ticketRepository;
    }

    @Transactional
    public TicketResponse createTicket(Long userId, CreateTicketRequest request) {

        Customer customer = customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer profile not found"));

        SupportTicket ticket = new SupportTicket();
        ticket.setSubject(request.getSubject());
        ticket.setDescription(request.getDescription());
        ticket.setCustomer(customer);

        // Status defaults to OPEN in the SupportTicket entity.
        SupportTicket savedTicket = ticketRepository.save(ticket);

        return new TicketResponse(
                savedTicket.getId(),
                savedTicket.getSubject(),
                savedTicket.getDescription(),
                savedTicket.getStatus(),
                savedTicket.getCreatedAt(),
                savedTicket.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicketById(Long ticketId, Long userId) {

        SupportTicket ticket = ticketRepository
                .findByIdAndCustomerUserId(ticketId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ticket not found"));

        return new TicketResponse(
                ticket.getId(),
                ticket.getSubject(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Page<TicketResponse> getCustomerTickets(
            Long userId,
            int page,
            int size) {

        PaginationValidator.validate(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return ticketRepository
                .findByCustomerUserId(userId, pageable)
                .map(ticket -> new TicketResponse(
                        ticket.getId(),
                        ticket.getSubject(),
                        ticket.getDescription(),
                        ticket.getStatus(),
                        ticket.getCreatedAt(),
                        ticket.getUpdatedAt()
                ));
    }

    @Transactional
    public TicketResponse updateTicketStatus(
            Long ticketId,
            UpdateTicketStatusRequest request) {

        SupportTicket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ticket not found"));

        ticket.setStatus(request.getStatus());

        return new TicketResponse(
                ticket.getId(),
                ticket.getSubject(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Page<TicketResponse> getAllTickets(int page, int size) {
        PaginationValidator.validate(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return ticketRepository.findAll(pageable)
                .map(ticket -> new TicketResponse(
                        ticket.getId(),
                        ticket.getSubject(),
                        ticket.getDescription(),
                        ticket.getStatus(),
                        ticket.getCreatedAt(),
                        ticket.getUpdatedAt()
                ));
    }

    @Transactional(readOnly = true)
    public Page<TicketResponse> getTicketsByStatus(
            TicketStatus status,
            int page,
            int size) {

        PaginationValidator.validate(page, size);

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        return ticketRepository.findByStatus(status, pageable)
                .map(ticket -> new TicketResponse(
                        ticket.getId(),
                        ticket.getSubject(),
                        ticket.getDescription(),
                        ticket.getStatus(),
                        ticket.getCreatedAt(),
                        ticket.getUpdatedAt()
                ));
    }
}