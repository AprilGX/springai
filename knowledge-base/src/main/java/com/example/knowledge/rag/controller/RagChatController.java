package com.example.knowledge.rag.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.example.knowledge.rag.service.RagChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RagChatController {

    private static final Logger log = LoggerFactory.getLogger(RagChatController.class);

    private final RagChatService ragChatService;

    public RagChatController(RagChatService ragChatService) {
        this.ragChatService = ragChatService;
    }

    @GetMapping("/api/v1/chat")
    @SentinelResource(
            value = "ragChat",
            blockHandler = "ragChatBlock",
            fallback = "ragChatFallback"
    )
    public ResponseEntity<Map<String, String>> chat(@RequestParam String message) {
        String reply = ragChatService.chat(message);
        return ResponseEntity.ok(Map.of("reply", reply));
    }

    public static ResponseEntity<Map<String, String>> ragChatBlock(String message, BlockException e) {
        log.warn("Sentinel 阻断: {}", e.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(Map.of("reply", "当前请求人数过多，请稍后重试。"));
    }

    public static ResponseEntity<Map<String, String>> ragChatFallback(String message, Throwable t) {
        log.error("RAG 链路异常: {}", t.getMessage(), t);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("reply", "知识库服务暂时不可用，请尝试换个问法或稍后重试。"));
    }
}
