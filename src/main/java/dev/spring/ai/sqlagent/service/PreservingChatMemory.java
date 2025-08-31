package dev.spring.ai.sqlagent.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// 4. Custom ChatMemory that NEVER deletes messages (preserves complete history)
@Component
public class PreservingChatMemory implements ChatMemory {

    private final ChatMemoryRepository repository;
    private final int maxContextMessages;
    private static final Logger logger = LoggerFactory.getLogger(PreservingChatMemory.class);

    public PreservingChatMemory(@Qualifier("unifiedChatMemoryRepository") ChatMemoryRepository repository,
                                @Value("${app.chat.max-context-messages:10}") int maxContextMessages) {
        this.repository = repository;
        this.maxContextMessages = maxContextMessages;
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        logger.debug("📝 Adding {} messages to conversation: {} (PRESERVING ALL HISTORY)",
                messages.size(), conversationId);

        // Get existing messages
        List<Message> existingMessages = repository.findByConversationId(conversationId);

        // Create new combined list (preserving ALL history)
        List<Message> allMessages = new ArrayList<>(existingMessages);
        allMessages.addAll(messages);

        // Save ALL messages (complete history)
        repository.saveAll(conversationId, allMessages);

        logger.info("✅ Conversation {} now has {} total messages (ALL preserved)",
                conversationId, allMessages.size());
    }

    @Override
    public List<Message> get(String conversationId) {
        logger.debug("🔍 Getting messages for conversation: {}", conversationId);

        List<Message> allMessages = repository.findByConversationId(conversationId);

        // Apply windowing for AI context WITHOUT affecting storage
        List<Message> contextMessages;
        if (allMessages.size() > maxContextMessages) {
            contextMessages = allMessages.subList(allMessages.size() - maxContextMessages, allMessages.size());
        } else {
            contextMessages = allMessages;
        }

        logger.debug("📊 Providing {} messages to AI out of {} total stored",
                contextMessages.size(), allMessages.size());

        return contextMessages;
    }

    @Override
    public void clear(String conversationId) {
        logger.debug("🗑️ Clearing conversation: {}", conversationId);
        repository.deleteByConversationId(conversationId);
    }

    /**
     * Get complete history (all messages) - CUSTOM method for our use case
     */
    public List<Message> getCompleteHistory(String conversationId) {
        return repository.findByConversationId(conversationId);
    }

    /**
     * Get context messages for AI (windowed) - CUSTOM method for our use case
     */
    public List<Message> getContextMessages(String conversationId) {
        List<Message> allMessages = repository.findByConversationId(conversationId);

        if (allMessages.size() <= maxContextMessages) {
            return allMessages;
        }

        return allMessages.subList(allMessages.size() - maxContextMessages, allMessages.size());
    }
}
