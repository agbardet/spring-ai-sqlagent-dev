package dev.spring.ai.sqlagent.repository;

import dev.spring.ai.sqlagent.entity.ChatHistoryEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

// 3. Custom ChatMemoryRepository that uses our single table - Spring AI 1.0 GA Interface
@Component
public class UnifiedChatMemoryRepository implements ChatMemoryRepository {

    private final ChatHistoryRepository repository;
    private static final Logger logger = LoggerFactory.getLogger(UnifiedChatMemoryRepository.class);

    public UnifiedChatMemoryRepository(ChatHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<String> findConversationIds() {
        logger.debug("🔍 Finding all conversation IDs");

        List<String> conversationIds = repository.findDistinctConversationIds();

        logger.debug("📊 Found {} unique conversations", conversationIds.size());
        return conversationIds;
    }

    @Override
    public List<Message> findByConversationId(String conversationId) {
        logger.debug("🔍 Finding ALL messages for conversation: {} (COMPLETE HISTORY)", conversationId);

        List<ChatHistoryEntity> entities = repository.findByConversationIdOrderByTimestampAsc(conversationId);

        logger.debug("📊 Retrieved {} messages for conversation {}", entities.size(), conversationId);

        return entities.stream()
                .map(ChatHistoryEntity::toSpringAIMessage)
                .collect(Collectors.toList());
    }

    @Override
    public void saveAll(String conversationId, List<Message> messages) {
        logger.debug("💾 REPLACING all messages for conversation: {} with {} new messages", conversationId, messages.size());

        // First, delete existing messages for this conversation
        deleteByConversationId(conversationId);

        // Then save all new messages
        for (Message message : messages) {
            ChatHistoryEntity entity = new ChatHistoryEntity(
                    conversationId,
                    mapMessageType(message),
                    message.getText(),
                    null // userId can be set separately if needed
            );
            repository.save(entity);
            logger.debug("💾 PERMANENTLY saved message: {}", truncateForLog(message.getText()));
        }

        long totalCount = repository.countByConversationId(conversationId);
        logger.info("✅ Conversation {} now has {} total messages (replaced all previous)", conversationId, totalCount);
    }

    @Override
    public void deleteByConversationId(String conversationId) {
        logger.debug("🗑️ Deleting ALL messages for conversation: {}", conversationId);

        List<ChatHistoryEntity> entities = repository.findByConversationIdOrderByTimestampAsc(conversationId);
        repository.deleteAll(entities);

        logger.info("🗑️ Deleted {} messages from conversation {}", entities.size(), conversationId);
    }

    private MessageType mapMessageType(Message message) {
        if (message instanceof UserMessage) return MessageType.USER;
        if (message instanceof AssistantMessage) return MessageType.ASSISTANT;
        if (message instanceof SystemMessage) return MessageType.SYSTEM;
        return MessageType.USER;
    }

    private String truncateForLog(String content) {
        if (content == null) return "null";
        return content.length() > 100 ? content.substring(0, 100) + "..." : content;
    }
}
