package com.example.knowledge.rag.controller;

import com.example.knowledge.rag.service.RagChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
public class RagChatController {

    private static final Logger log = LoggerFactory.getLogger(RagChatController.class);

    private final RagChatService ragChatService;

    public RagChatController(RagChatService ragChatService) {
        this.ragChatService = ragChatService;
    }

    @GetMapping("/api/v1/chat")
    public SseEmitter chatStream(@RequestParam String message) {
        return ragChatService.chatStream(message);
    }

    @GetMapping("/api/v1/chat/sync")
    public ResponseEntity<Map<String, String>> chatSync(@RequestParam String message) {
        String reply = ragChatService.chat(message);
        return ResponseEntity.ok(Map.of("reply", reply));
    }
}
