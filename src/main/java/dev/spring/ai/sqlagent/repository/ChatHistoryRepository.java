package dev.spring.ai.sqlagent.repository;

import dev.spring.ai.sqlagent.entity.ChatHistoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChatHistoryRepository extends JpaRepository<ChatHistoryEntity, Long> {

    // Get all messages for a conversation, ordered by timestamp
    List<ChatHistoryEntity> findByConversationIdOrderByTimestampAsc(String conversationId);

    // Get all messages for a user across all conversations
    List<ChatHistoryEntity> findByUserIdOrderByTimestampAsc(String userId);

    // Get conversation history with pagination
    Page<ChatHistoryEntity> findByConversationIdOrderByTimestampAsc(String conversationId, Pageable pageable);

    // Count messages in a conversation
    long countByConversationId(String conversationId);

    // Delete old conversations (for cleanup)
    void deleteByConversationIdAndTimestampBefore(String conversationId, LocalDateTime cutoffDate);
}
