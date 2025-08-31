package dev.spring.ai.sqlagent.controller;

// 14. Monitoring and Health Checks

import dev.spring.ai.sqlagent.repository.ChatHistoryRepository;
import dev.spring.ai.sqlagent.service.PreservingChatMemory;
import org.springframework.ai.chat.messages.MessageType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat/admin")
public class ChatAdminController {

    private final ChatHistoryRepository repository;
    private final PreservingChatMemory chatMemory;

    public ChatAdminController(ChatHistoryRepository repository, PreservingChatMemory chatMemory) {
        this.repository = repository;
        this.chatMemory = chatMemory;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        Map<String, Object> status = new HashMap<>();

        try {
            long totalMessages = repository.count();
            List<String> conversations = repository.findDistinctConversationIds();

            status.put("status", "UP");
            status.put("totalMessages", totalMessages);
            status.put("totalConversations", conversations.size());
            status.put("timestamp", LocalDateTime.now());

            return ResponseEntity.ok(status);

        } catch (Exception e) {
            status.put("status", "DOWN");
            status.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(status);
        }
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getGlobalStats() {
        Map<String, Object> stats = new HashMap<>();

        try {
            long totalMessages = repository.count();
            List<String> conversations = repository.findDistinctConversationIds();

            // Count messages by type
            long userMessages = repository.countByMessageType(MessageType.USER);
            long assistantMessages = repository.countByMessageType(MessageType.ASSISTANT);
            long systemMessages = repository.countByMessageType(MessageType.SYSTEM);

            stats.put("totalMessages", totalMessages);
            stats.put("totalConversations", conversations.size());
            stats.put("userMessages", userMessages);
            stats.put("assistantMessages", assistantMessages);
            stats.put("systemMessages", systemMessages);
            stats.put("timestamp", LocalDateTime.now());

            return ResponseEntity.ok(stats);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}