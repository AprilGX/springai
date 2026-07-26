package com.example.knowledge.rag.controller;

import com.example.knowledge.rag.service.RagChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * RAG 对话控制器 —— 对外暴露知识库问答接口。
 */
@RestController
public class RagChatController {

    private final RagChatService ragChatService;

    public RagChatController(RagChatService ragChatService) {
        this.ragChatService = ragChatService;
    }

    /**
     * 知识库问答接口。
     *
     * <p>用户输入问题 → 后端检索相关文档片段 → 组装增强 Prompt →
     * LLM 生成回答。整个链路在单个请求中同步完成。</p>
     *
     * @param message 用户问题
     * @return LLM 基于知识库生成的回答
     */
    @GetMapping("/api/v1/chat")
    public Map<String, String> chat(@RequestParam String message) {
        String reply = ragChatService.chat(message);
        return Map.of("reply", reply);
    }
}
