package dev.spring.ai.sqlagent.controller;

import dev.spring.ai.sqlagent.dto.ConversationStats;
import dev.spring.ai.sqlagent.entity.ChatHistoryEntity;
import dev.spring.ai.sqlagent.service.CompleteChatHistoryService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class AutomaticChatController {

    private final ChatClient ollamaChatClient; // Already configured with auto-saving advisor!
    private final CompleteChatHistoryService historyService; // Only for retrieving history

    public AutomaticChatController(ChatClient ollamaChatClient, CompleteChatHistoryService historyService) {
        this.ollamaChatClient = ollamaChatClient;
        this.historyService = historyService;
    }

    /**
     * Simple chat endpoint - ALL saving happens automatically!
     */
    @PostMapping("/my-message")
    public String chat(@RequestParam String conversationId,
                       @RequestParam String message,
                       @RequestParam(required = false) String userId) {

        // 🎉 This is ALL you need! The advisor handles saving automatically
        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param("userId", userId) // Custom parameter for our advisor
                )
                .call()
                .content();

        // ✨ Behind the scenes:
        // 1. CompleteChatHistoryAdvisor intercepts the request via adviseCall()
        // 2. Saves user message to complete_chat_history
        // 3. Calls callAdvisorChain.nextCall() to proceed with AI model
        // 4. Saves AI response to complete_chat_history
        // 5. Returns the response
    }

    /**
     * Streaming chat - also automatically saved!
     */
    @PostMapping("/my-stream")
    public Flux<String> streamChat(@RequestParam String conversationId,
                                   @RequestParam String message,
                                   @RequestParam(required = false) String userId) {

        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param("userId", userId)
                )
                .stream()
                .content();
        // ✨ Behind the scenes for streaming:
        // 1. CompleteChatHistoryAdvisor intercepts via adviseStream()
        // 2. Saves user message immediately
        // 3. Collects all streaming chunks
        // 4. Saves the final aggregated response
    }

    /**
     * Get complete conversation history (read-only operation)
     */
    @GetMapping("/my-history/{conversationId}")
    public List<ChatHistoryEntity> getHistory(@PathVariable String conversationId) {
        return historyService.getCompleteConversationHistory(conversationId);
    }

    /**
     * Get conversation statistics
     */
    @GetMapping("/my-stats/{conversationId}")
    public ConversationStats getStats(@PathVariable String conversationId) {
        return historyService.getConversationStats(conversationId);
    }

    /**
     * Example of multiple advisors with automatic saving
     */
/*    @PostMapping("/chat-with-rag")
    public String chatWithRAG(@RequestParam String conversationId,
                              @RequestParam String message,
                              @RequestParam(required = false) String userId,
                              VectorStore vectorStore) {

        return chatClient.prompt()
                .user(message)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param("userId", userId)
                        .advisors(
                                MessageChatMemoryAdvisor.builder(*//* chatMemory *//*).build(),
                                QuestionAnswerAdvisor.builder(vectorStore).build(),
                                new CompleteChatHistoryAdvisor(historyService) // Auto-saving still works!
                        )
                )
                .call()
                .content();
    }*/
}

