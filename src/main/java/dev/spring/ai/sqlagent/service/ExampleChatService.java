package dev.spring.ai.sqlagent.service;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class ExampleChatService {

    private final ChatClient ollamaChatClient;

    public ExampleChatService(ChatClient ollamaChatClient) {
        this.ollamaChatClient = ollamaChatClient;
    }

    // Simple usage - everything saved automatically
    public String simpleChat(String message) {
        return ollamaChatClient.prompt()
                .user(message)
                .call()
                .content();
        // ✅ Automatically saved to complete_chat_history with default conversation ID!
    }

    // With specific conversation
    public String chatWithConversation(String conversationId, String message) {
        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
        // ✅ Automatically saved with correct conversationId!
    }

    // With user tracking
    public String chatWithUser(String conversationId, String message, String userId) {
        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a
                        .param(ChatMemory.CONVERSATION_ID, conversationId)
                        .param("userId", userId))
                .call()
                .content();
        // ✅ Automatically saved with conversation ID and user ID!
    }

    // Streaming with automatic saving
    public Flux<String> streamingChat(String conversationId, String message) {
        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content();
        // ✅ User message saved immediately, AI response saved after streaming completes!
    }

    // Skip auto-save for specific calls (if needed)
    public String chatWithoutSaving(String message) {
        // You could implement a skipAutoSave parameter check in the advisor
        return ollamaChatClient.prompt()
                .user(message)
                .advisors(a -> a.param("skipAutoSave", true))
                .call()
                .content();
        // ⏭️ Could skip automatic saving for this specific call
    }
}