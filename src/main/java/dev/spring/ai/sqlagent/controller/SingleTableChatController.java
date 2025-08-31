package dev.spring.ai.sqlagent.controller;

import dev.spring.ai.sqlagent.dto.ConversationStats;
import dev.spring.ai.sqlagent.entity.ChatHistoryEntity;
import dev.spring.ai.sqlagent.repository.UnifiedChatMemoryRepository;
import dev.spring.ai.sqlagent.service.CompleteChatHistoryService;
import dev.spring.ai.sqlagent.service.PreservingChatMemory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;

import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

// 8. Controller with BOTH synchronous and streaming endpoints
@RestController
@RequestMapping("/api/chat")
public class SingleTableChatController {

    private static final Logger logger = LoggerFactory.getLogger(SingleTableChatController.class);

    private final ChatClient ollamaChatClient;
    private final CompleteChatHistoryService historyService;
    private final UnifiedChatMemoryRepository chatMemoryRepository;
    private final PreservingChatMemory chatMemory;

    public SingleTableChatController(ChatClient ollamaChatClient,
                                     CompleteChatHistoryService historyService,
                                     UnifiedChatMemoryRepository chatMemoryRepository,
                                     PreservingChatMemory chatMemory) {
        this.ollamaChatClient = ollamaChatClient;
        this.historyService = historyService;
        this.chatMemoryRepository = chatMemoryRepository;
        this.chatMemory = chatMemory;
    }

    /**
     * SYNCHRONOUS chat endpoint - ALL saving happens automatically!
     */
    @PostMapping("/message")
    public String chat(@RequestParam String conversationId,
                       @RequestParam String message,
                       @RequestParam(required = false) String userId) {

        logger.info("🗨️ [SYNC] Processing chat request for conversation: {}", conversationId);

        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param("userId", userId))
                .call()
                .content();

        // ✨ What happens:
        // 1. MessageChatMemoryAdvisor calls our PreservingChatMemory
        // 2. PreservingChatMemory saves ALL messages (never deletes)
        // 3. AI gets windowed context via get(conversationId)
        // 4. CompleteChatHistoryAdvisor enhances with userId
        // 5. Complete history preserved forever!
    }

    /**
     * STREAMING chat endpoint - Also saves everything automatically!
     */
    @PostMapping("/stream")
    public Flux<String> streamChat(@RequestParam String conversationId,
                                   @RequestParam String message,
                                   @RequestParam(required = false) String userId) {

        logger.info("🌊 [STREAM] Processing streaming chat for conversation: {}", conversationId);

        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param("userId", userId))
                .stream()
                .content();

        // ✨ What happens for streaming:
        // 1. MessageChatMemoryAdvisor saves user message immediately
        // 2. AI streams response chunks
        // 3. CompleteChatHistoryAdvisor collects all chunks
        // 4. Final aggregated response gets saved
        // 5. Messages enhanced with userId
        // 6. Complete history preserved + streaming UX!
    }

    /**
     * STREAMING chat with Server-Sent Events (SSE)
     */
    @GetMapping(value = "/stream-sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamChatSSE(@RequestParam String conversationId,
                                      @RequestParam String message,
                                      @RequestParam(required = false) String userId) {

        logger.info("📡 [SSE] Processing SSE streaming for conversation: {}", conversationId);

        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param("userId", userId))
                .stream()
                .content()
                .map(chunk -> "data: " + chunk + "\n\n")  // SSE format
                .concatWith(Flux.just("data: [DONE]\n\n")); // End marker
    }

    /**
     * STREAMING chat with custom response format
     */
    @PostMapping("/stream-responses")
    public Flux<ChatClientResponse> streamChatResponses(@RequestParam String conversationId,
                                                        @RequestParam String message,
                                                        @RequestParam(required = false) String userId) {

        logger.info("📊 [RESPONSES] Processing streaming responses for conversation: {}", conversationId);

        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param("userId", userId))
                .stream()
                .chatClientResponse();  // Returns full ChatClientResponse objects
    }

    /**
     * Get complete conversation history (read-only)
     */
    @GetMapping("/history/{conversationId}")
    public List<ChatHistoryEntity> getCompleteHistory(@PathVariable String conversationId) {
        return historyService.getCompleteConversationHistory(conversationId);
    }

    /**
     * Get current AI context (windowed messages)
     */
    @GetMapping("/context/{conversationId}")
    public List<Message> getCurrentContext(@PathVariable String conversationId) {
        return chatMemory.getContextMessages(conversationId);
    }

    /**
     * Get all messages as Spring AI Message objects
     */
    @GetMapping("/all-messages/{conversationId}")
    public List<Message> getAllMessages(@PathVariable String conversationId) {
        return chatMemory.getCompleteHistory(conversationId);
    }

    /**
     * Get all conversation IDs
     */
    @GetMapping("/conversations")
    public List<String> getAllConversations() {
        return chatMemoryRepository.findConversationIds();
    }

    /**
     * Get conversation statistics
     */
    @GetMapping("/stats/{conversationId}")
    public ConversationStats getStats(@PathVariable String conversationId) {
        return historyService.getConversationStats(conversationId);
    }

    /**
     * Clear conversation (delete all messages)
     */
    @DeleteMapping("/conversations/{conversationId}")
    public ResponseEntity<String> clearConversation(@PathVariable String conversationId) {
        try {
            chatMemory.clear(conversationId);
            return ResponseEntity.ok("Conversation " + conversationId + " cleared successfully");
        } catch (Exception e) {
            logger.error("Error clearing conversation: {}", conversationId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error clearing conversation: " + e.getMessage());
        }
    }

    }

