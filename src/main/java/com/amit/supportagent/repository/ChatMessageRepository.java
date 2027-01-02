
package com.amit.supportagent.repository;

import com.amit.supportagent.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, Long> {

    Page<ChatMessage> findByConversationIdOrderByCreatedAtAsc(
            Long conversationId,
            Pageable pageable
    );

    List<ChatMessage> findByConversationId(
            Long conversationId,
            Pageable pageable
    );
}
