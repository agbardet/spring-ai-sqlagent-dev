package dev.spring.ai.sqlagent.controller;



import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PromptStuffingController {

    private final ChatClient ollamaChatClient;

    @Value("classpath:/prompts/systemPromptTemplate.st")
    Resource systemPromptTemplate;;

    public PromptStuffingController(ChatClient ollamaChatClient) {
        this.ollamaChatClient = ollamaChatClient;
    }

    @GetMapping("/prompt-stuffing")
    public String promptStuffing(@RequestParam("message") String message) {
        return ollamaChatClient
                .prompt()
                .options(OllamaOptions.builder()
                        .model("llama3.2:latest").build())
                .system(systemPromptTemplate)
                .user(message)
                .call().content();
    }
}
