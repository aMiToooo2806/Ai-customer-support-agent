package com.amit.supportagent.repository;

import com.amit.supportagent.entity.Conversation;
import com.amit.supportagent.enums.ConversationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConversationRepository
        extends JpaRepository<Conversation, Long> {

    Page<Conversation> findByCustomerUserId(
            Long userId,
            Pageable pageable
    );

    Optional<Conversation> findByIdAndCustomerUserId(
            Long conversationId,
            Long userId
    );

    Page<Conversation> findByCustomerUserIdAndStatus(
            Long userId,
            ConversationStatus status,
            Pageable pageable
    );
}