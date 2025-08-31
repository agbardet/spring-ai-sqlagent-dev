package dev.spring.ai.sqlagent.advisor;

import dev.spring.ai.sqlagent.entity.ChatHistoryEntity;
import dev.spring.ai.sqlagent.repository.ChatHistoryRepository;
import dev.spring.ai.sqlagent.service.CompleteChatHistoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

@Component
public class CompleteChatHistoryAdvisor implements CallAdvisor, StreamAdvisor {

    private final ChatHistoryRepository repository;
    private static final Logger logger = LoggerFactory.getLogger(CompleteChatHistoryAdvisor.class);

    public CompleteChatHistoryAdvisor(ChatHistoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public String getName() {
        return "CompleteChatHistoryAdvisor";
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE; // Run AFTER MessageChatMemoryAdvisor
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        String conversationId = extractConversationId(request);
        String userId = extractUserId(request);

        logger.debug("🔄 [SYNC] Enhancing messages with metadata for conversation: {}", conversationId);

        try {
            // MessageChatMemoryAdvisor with PreservingChatMemory already saves ALL messages
            // We just need to enhance them with userId metadata
            enhanceRecentMessagesWithUserId(conversationId, userId);

            // Continue with the chain
            return chain.nextCall(request);

        } catch (Exception e) {
            logger.error("❌ Error in CompleteChatHistoryAdvisor [SYNC]", e);
            return chain.nextCall(request);
        }
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest request, StreamAdvisorChain chain) {
        String conversationId = extractConversationId(request);
        String userId = extractUserId(request);

        logger.debug("🔄 [STREAM] Processing streaming request for conversation: {}", conversationId);

        try {
            // For streaming, we need to:
            // 1. Let MessageChatMemoryAdvisor save user message first
            // 2. Collect streaming responses
            // 3. Enhance messages with userId after streaming completes

            return chain.nextStream(request)
                    .collectList() // Collect all streaming chunks
                    .flatMapMany(responses -> {
                        try {
                            // Aggregate streaming response content
                            String aggregatedContent = aggregateStreamingResponses(responses);

                            if (!aggregatedContent.isEmpty()) {
                                logger.debug("📊 [STREAM] Aggregated {} streaming responses: {}",
                                        responses.size(), truncateForLog(aggregatedContent));
                            }

                            // Enhance recent messages with userId metadata
                            enhanceRecentMessagesWithUserId(conversationId, userId);

                            logger.info("✅ [STREAM] Enhanced streaming interaction for conversation: {}", conversationId);

                        } catch (Exception e) {
                            logger.error("❌ Error processing streaming response for conversation: {}", conversationId, e);
                        }

                        // Return the original responses as a stream
                        return Flux.fromIterable(responses);
                    })
                    .onErrorResume(error -> {
                        logger.error("❌ Error in streaming advisor chain", error);
                        // Continue with original stream on error
                        return chain.nextStream(request);
                    });

        } catch (Exception e) {
            logger.error("❌ Error in CompleteChatHistoryAdvisor [STREAM]", e);
            return chain.nextStream(request);
        }
    }

    private void enhanceRecentMessagesWithUserId(String conversationId, String userId) {
        if (userId != null) {
            try {
                // Update recent messages that don't have userId set
                List<ChatHistoryEntity> recentMessages = repository.findLastNMessagesByConversationId(conversationId, 5);
                for (ChatHistoryEntity message : recentMessages) {
                    if (message.getUserId() == null) {
                        message.setUserId(userId);
                        repository.save(message);
                        logger.debug("🏷️ Enhanced message {} with userId: {}", message.getId(), userId);
                    }
                }
            } catch (Exception e) {
                logger.error("Failed to enhance messages with userId", e);
            }
        }
    }

    /**
     * Aggregate streaming responses into a single content string
     */
    private String aggregateStreamingResponses(List<ChatClientResponse> responses) {
        if (responses == null || responses.isEmpty()) {
            return "";
        }

        StringBuilder aggregatedContent = new StringBuilder();

        for (ChatClientResponse response : responses) {
            if (response != null && response.chatResponse() != null
                    && response.chatResponse().getResult() != null
                    && response.chatResponse().getResult().getOutput() != null) {

                String content = response.chatResponse().getResult().getOutput().getText();
                if (content != null && !content.isEmpty()) {
                    aggregatedContent.append(content);
                }
            }
        }

        return aggregatedContent.toString();
    }

    private String extractConversationId(ChatClientRequest request) {
        Map<String, Object> context = request.context();
        Object conversationId = context.get(ChatMemory.CONVERSATION_ID);
        return conversationId != null ? conversationId.toString() : "default";
    }

    private String extractUserId(ChatClientRequest request) {
        Map<String, Object> context = request.context();
        Object userId = context.get("userId");
        return userId != null ? userId.toString() : null;
    }

    private String truncateForLog(String content) {
        if (content == null) return "null";
        return content.length() > 100 ? content.substring(0, 100) + "..." : content;
    }
}