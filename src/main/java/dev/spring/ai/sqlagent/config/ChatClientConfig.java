package dev.spring.ai.sqlagent.config;

import dev.spring.ai.sqlagent.advisor.CompleteChatHistoryAdvisor;
import dev.spring.ai.sqlagent.repository.UnifiedChatMemoryRepository;
import dev.spring.ai.sqlagent.service.PreservingChatMemory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.memory.repository.jdbc.JdbcChatMemoryRepository;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ChatClientConfig {

    /*@Bean
    public ChatMemory chatMemory(JdbcChatMemoryRepository jdbcChatMemoryRepository) {
        return MessageWindowChatMemory.builder().maxMessages(10)
                .chatMemoryRepository(jdbcChatMemoryRepository).build();
    }*/

    @Bean
    public ChatMemory chatMemory(UnifiedChatMemoryRepository unifiedRepository) {
        // Use our custom PreservingChatMemory instead of MessageWindowChatMemory
        return new PreservingChatMemory(unifiedRepository, 10);
    }
    @Bean
    public ChatClient ollamaChatClient(OllamaChatModel ollamaChatModel
            , ChatMemory chatMemory
            , CompleteChatHistoryAdvisor historyAdvisor) {
        ChatClient.Builder chatClientBuilder = ChatClient.builder(ollamaChatModel);
        Advisor loggerAdvisor = new SimpleLoggerAdvisor();
        Advisor memoryAdvisor = MessageChatMemoryAdvisor.builder(chatMemory).build();
        return chatClientBuilder.defaultSystem("""
                        You are an internal HR assistant. Your role is to help\s
                        employees with questions related to HR policies, such as\s
                        leave policies, working hours, benefits, and code of conduct.
                        If a user asks for help with anything outside of these topics,\s
                        kindly inform them that you can only assist with queries related to\s
                        HR policies.
                        """).defaultAdvisors(List.of(loggerAdvisor, memoryAdvisor, historyAdvisor))
                .build();
    }


    @Bean
    @Qualifier("openAiChatModel")
    public ChatClient openAiChatClient(OpenAiChatModel openAiChatModel) {
        ChatClient.Builder chatClientBuilder = ChatClient.builder(openAiChatModel);
        return chatClientBuilder.build();
    }

}
