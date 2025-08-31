package dev.spring.ai.sqlagent.service;

import dev.spring.ai.sqlagent.dto.ConversationStats;
import dev.spring.ai.sqlagent.entity.ChatHistoryEntity;
import dev.spring.ai.sqlagent.repository.ChatHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CompleteChatHistoryService {

    private final ChatHistoryRepository repository;
    private static final Logger logger = LoggerFactory.getLogger(CompleteChatHistoryService.class);

    public CompleteChatHistoryService(ChatHistoryRepository repository) {
        this.repository = repository;
    }

    public ChatHistoryEntity saveUserMessage(String conversationId, String content, String userId) {
        logger.debug("Saving USER message for conversation: {}", conversationId);
        ChatHistoryEntity entity = new ChatHistoryEntity(conversationId, MessageType.USER, content, userId);
        return repository.save(entity);
    }

    public ChatHistoryEntity saveAssistantMessage(String conversationId, String content, String userId) {
        logger.debug("Saving ASSISTANT message for conversation: {}", conversationId);
        ChatHistoryEntity entity = new ChatHistoryEntity(conversationId, MessageType.ASSISTANT, content, userId);
        return repository.save(entity);
    }

    @Transactional
    public List<ChatHistoryEntity> getCompleteConversationHistory(String conversationId) {
        logger.debug("Retrieving complete history for conversation: {}", conversationId);
        return repository.findByConversationIdOrderByTimestampAsc(conversationId);
    }

    @Transactional(readOnly = true)
    public ConversationStats getConversationStats(String conversationId) {
        List<ChatHistoryEntity> messages = repository.findByConversationIdOrderByTimestampAsc(conversationId);

        long userMessages = messages.stream().filter(m -> m.getMessageType() == MessageType.USER).count();
        long assistantMessages = messages.stream().filter(m -> m.getMessageType() == MessageType.ASSISTANT).count();
        long totalMessages = messages.size();

        return new ConversationStats(conversationId, totalMessages, userMessages, assistantMessages);
    }


}
