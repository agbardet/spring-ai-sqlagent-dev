package dev.spring.ai.sqlagent.repository;

import dev.spring.ai.sqlagent.entity.ChatHistoryEntity;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ChatHistoryRepository extends JpaRepository<ChatHistoryEntity, Long> {

    // For Spring AI ChatMemory (windowed queries)
    @Query("SELECT c FROM ChatHistoryEntity c WHERE c.conversationId = :conversationId " +
            "ORDER BY c.timestamp DESC LIMIT :maxMessages")
    List<ChatHistoryEntity> findLastNMessagesByConversationId(@Param("conversationId") String conversationId,
                                                              @Param("maxMessages") int maxMessages);

    // For complete history (all messages)
    List<ChatHistoryEntity> findByConversationIdOrderByTimestampAsc(String conversationId);

    // For finding all conversation IDs
    @Query("SELECT DISTINCT c.conversationId FROM ChatHistoryEntity c ORDER BY c.conversationId")
    List<String> findDistinctConversationIds();

    // For analytics by message type
    @Query("SELECT COUNT(c) FROM ChatHistoryEntity c WHERE c.messageType = :messageType")
    long countByMessageType(@Param("messageType") MessageType messageType);

    // For analytics
    long countByConversationId(String conversationId);

    // For cleanup (if needed)
    void deleteByConversationIdAndTimestampBefore(String conversationId, LocalDateTime cutoffDate);
}