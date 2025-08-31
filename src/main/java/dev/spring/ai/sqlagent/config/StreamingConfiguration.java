package dev.spring.ai.sqlagent.config;

import dev.spring.ai.sqlagent.advisor.CompleteChatHistoryAdvisor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class StreamingConfiguration {

    @Bean
    @ConditionalOnProperty(name = "app.chat.streaming.enabled", havingValue = "true", matchIfMissing = true)
    public ChatClient streamingOptimizedChatClient(ChatModel ollamaChatModel,
                                                  ChatMemory chatMemory,
                                                  CompleteChatHistoryAdvisor historyAdvisor) {
        return ChatClient.builder(ollamaChatModel)
                .defaultAdvisors(
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        historyAdvisor
                )
                .build();
    }

    @Bean
    public TaskExecutor chatStreamingExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(25);
        executor.setThreadNamePrefix("chat-streaming-");
        executor.initialize();
        return executor;
    }
}