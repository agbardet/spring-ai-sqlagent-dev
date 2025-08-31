package dev.spring.ai.sqlagent.advisor;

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

    private final CompleteChatHistoryService historyService;
    private static final Logger logger = LoggerFactory.getLogger(CompleteChatHistoryAdvisor.class);

    // Default conversation ID when none is provided
    private static final String DEFAULT_CONVERSATION_ID = "default";

    public CompleteChatHistoryAdvisor(CompleteChatHistoryService historyService) {
        this.historyService = historyService;
    }

    @Override
    public String getName() {
        return "CompleteChatHistoryAdvisor";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100; // Run after memory advisor but before others
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest chatClientRequest, CallAdvisorChain callAdvisorChain) {
        // Extract conversation ID and user ID from request
        String conversationId = extractConversationId(chatClientRequest);
        String userId = extractUserId(chatClientRequest);

        logger.debug("🔄 Intercepting SYNCHRONOUS chat interaction for conversation: {}", conversationId);

        try {
            // 1. AUTOMATICALLY SAVE USER MESSAGE(S) BEFORE AI CALL
            saveUserMessages(chatClientRequest, conversationId, userId);

            // 2. Proceed with the AI call using the advisor chain
            ChatClientResponse response = callAdvisorChain.nextCall(chatClientRequest);

            // 3. AUTOMATICALLY SAVE AI RESPONSE AFTER AI CALL
            saveAssistantResponse(response, conversationId, userId);

            logger.info("Automatically saved complete SYNCHRONOUS interaction for conversation: {}", conversationId);
            return response;

        } catch (Exception e) {
            logger.error("Error in CompleteChatHistoryAdvisor for conversation: {}", conversationId, e);
            // Continue with the chain even if saving fails - don't break the user experience
            return callAdvisorChain.nextCall(chatClientRequest);
        }
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(ChatClientRequest chatClientRequest, StreamAdvisorChain streamAdvisorChain) {
        // Extract conversation ID and user ID from request
        String conversationId = extractConversationId(chatClientRequest);
        String userId = extractUserId(chatClientRequest);

        logger.debug("🔄 Intercepting STREAMING chat interaction for conversation: {}", conversationId);

        try {
            // 1. AUTOMATICALLY SAVE USER MESSAGE(S) BEFORE STREAMING STARTS
            saveUserMessages(chatClientRequest, conversationId, userId);

            // 2. Proceed with the streaming AI call
            Flux<ChatClientResponse> responseStream = streamAdvisorChain.nextStream(chatClientRequest);

            // 3. Collect streaming responses and save the final aggregated response
            return responseStream
                    .collectList()
                    .doOnNext(responses -> {
                        try {
                            // Aggregate all streaming responses into final response
                            String finalResponse = aggregateStreamingResponses(responses);
                            if (!finalResponse.isEmpty()) {
                                historyService.saveAssistantMessage(conversationId, finalResponse, userId);
                                logger.info("✅ Automatically saved complete STREAMING interaction for conversation: {}", conversationId);
                            }
                        } catch (Exception e) {
                            logger.error("Error saving streaming response for conversation: {}", conversationId, e);
                        }
                    })
                    .flatMapMany(Flux::fromIterable);

        } catch (Exception e) {
            logger.error("Error in streaming CompleteChatHistoryAdvisor for conversation: {}", conversationId, e);
            // Continue with the chain even if saving fails
            return streamAdvisorChain.nextStream(chatClientRequest);
        }
    }

    /**
     * Extract conversation ID from request advisor context
     */
    private String extractConversationId(ChatClientRequest request) {
        Map<String, Object> context = request.context();

        // Try to get from advisor context first
        Object conversationId = context.get(ChatMemory.CONVERSATION_ID);

        if (conversationId != null) {
            return conversationId.toString();
        }

        // Try custom parameter
        conversationId = context.get("conversationId");
        if (conversationId != null) {
            return conversationId.toString();
        }

        // Fallback to default
        return DEFAULT_CONVERSATION_ID;
    }

    /**
     * Extract user ID from request advisor context
     */
    private String extractUserId(ChatClientRequest request) {
        Map<String, Object> context = request.context();
        Object userId = context.get("userId");
        return userId != null ? userId.toString() : null;
    }

    /**
     * Save all user messages from the request
     */
    private void saveUserMessages(ChatClientRequest request, String conversationId, String userId) {
        request.prompt().getInstructions().stream()
                .filter(message -> message instanceof UserMessage)
                .forEach(userMessage -> {
                    try {
                        historyService.saveUserMessage(conversationId, userMessage.getText(), userId);
                        logger.debug("💾 Saved USER message: {}", truncateForLog(userMessage.getText()));
                    } catch (Exception e) {
                        logger.error("Failed to save user message", e);
                    }
                });
    }

    /**
     * Save AI assistant response from synchronous call
     */
    private void saveAssistantResponse(ChatClientResponse response, String conversationId, String userId) {
        if (response != null && response.chatResponse() != null
                && response.chatResponse().getResult() != null
                && response.chatResponse().getResult().getOutput() != null) {

            String aiResponse = response.chatResponse().getResult().getOutput().getText();
            try {
                historyService.saveAssistantMessage(conversationId, aiResponse, userId);
                logger.debug("💾 Saved ASSISTANT message: {}", truncateForLog(aiResponse));
            } catch (Exception e) {
                logger.error("Failed to save assistant message", e);
            }
        }
    }

    /**
     * Aggregate streaming responses into a single final response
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

    /**
     * Truncate message content for logging
     */
    private String truncateForLog(String content) {
        if (content == null) return "null";
        return content.length() > 100 ? content.substring(0, 100) + "..." : content;
    }
}