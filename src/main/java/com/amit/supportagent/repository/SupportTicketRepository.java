package com.amit.supportagent.repository;

import com.amit.supportagent.entity.SupportTicket;
import com.amit.supportagent.enums.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SupportTicketRepository
        extends JpaRepository<SupportTicket, Long> {

   //Retrieves only tickets belonging to the authenticated customer.
    Page<SupportTicket> findByCustomerUserId(
            Long userId,
            Pageable pageable
    );

    //Finds a ticket only if it belongs to that customer.
    Optional<SupportTicket> findByIdAndCustomerUserId(
            Long ticketId,
            Long userId
    );

    Page<SupportTicket> findByStatus(
            TicketStatus status,
            Pageable pageable
    );
}