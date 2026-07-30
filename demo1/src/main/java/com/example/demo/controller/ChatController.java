package com.example.demo.controller;

import com.example.demo.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@CrossOrigin(origins = "*")
@RestController
public class ChatController {

    private final ChatService chatService;

    public ChatController(@Autowired ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/api/models")
    public List<Map<String, String>> models() {
        return List.of(
                Map.of("id", "deepseek", "name", "DeepSeek V4 Flash"),
                Map.of("id", "kimi", "name", "Kimi K3")
        );
    }

    @GetMapping("/api/chat")
    public Map<String, String> chat(@RequestParam String message,
                                    @RequestParam(defaultValue = "kimi") String model) {
        String reply = chatService.chat(model, message);
        return Map.of("reply", reply);
    }
}
