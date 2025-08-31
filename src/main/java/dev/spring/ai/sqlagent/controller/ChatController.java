package dev.spring.ai.sqlagent.controller;


import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatClient ollamaChatClient;
    private final ChatClient openAiChatClient;

    public ChatController( @Qualifier("ollamaChatClient") ChatClient ollamaChatClient, @Qualifier("openAiChatClient") ChatClient openAiChatClient) {
        this.ollamaChatClient = ollamaChatClient;
        this.openAiChatClient = openAiChatClient;
    }

    @GetMapping("/chat")
    public String chat(@RequestParam("message") String message) {
        return ollamaChatClient.prompt().user(message).call().content();
    }
    @GetMapping("/openai/chat")
    public String openAIChat(@RequestParam("message") String message) {
        return openAiChatClient.prompt(message).call().content();
    }
}
