package dev.spring.ai.sqlagent.entity;


import jakarta.persistence.*;
import org.springframework.ai.chat.messages.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "chat_history")
public class ChatHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id", nullable = false)
    private String conversationId;

    @Column(name = "message_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private MessageType messageType;

    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "user_id")
    private String userId;

    // Constructors, getters, setters (same as before)
    public ChatHistoryEntity() {}

    public ChatHistoryEntity(String conversationId, MessageType messageType,
                             String content, String userId) {
        this.conversationId = conversationId;
        this.messageType = messageType;
        this.content = content;
        this.userId = userId;
        this.timestamp = LocalDateTime.now();
    }


    // Convert to Spring AI Message for context
    public Message toSpringAIMessage() {
        switch (messageType) {
            case USER:
                return new UserMessage(content);
            case ASSISTANT:
                return new AssistantMessage(content);
            case SYSTEM:
                return new SystemMessage(content);
            default:
                return new UserMessage(content);
        }
    }
    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getConversationId() { return conversationId; }
    public void setConversationId(String conversationId) { this.conversationId = conversationId; }

    public MessageType getMessageType() { return messageType; }
    public void setMessageType(MessageType messageType) { this.messageType = messageType; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
}

