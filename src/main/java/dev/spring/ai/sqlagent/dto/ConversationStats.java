package dev.spring.ai.sqlagent.dto;

public record ConversationStats(String conversationId, long totalMessages,
                                long userMessages, long assistantMessages) {}
