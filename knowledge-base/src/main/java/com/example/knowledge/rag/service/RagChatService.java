package com.example.knowledge.rag.service;

import com.example.knowledge.pipeline.LuceneIndexService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RagChatService {

    private static final Logger log = LoggerFactory.getLogger(RagChatService.class);
    private static final double RRF_K = 60.0;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final LuceneIndexService luceneIndexService;

    @Value("${knowledge.retrieval-top-k:5}")
    private int retrievalTopK;

    public RagChatService(@Qualifier("deepSeekChatModel") ChatModel chatModel,
                          VectorStore vectorStore,
                          LuceneIndexService luceneIndexService) {
        this.chatClient = ChatClient.builder(chatModel).build();
        this.vectorStore = vectorStore;
        this.luceneIndexService = luceneIndexService;
    }

    public String chat(String message) {
        List<Document> mergedResults = hybridSearch(message);
        String augmentedPrompt = buildPrompt(message, mergedResults);
        return chatClient.prompt()
                .user(augmentedPrompt)
                .call()
                .content();
    }

    public SseEmitter chatStream(String message) {
        SseEmitter emitter = new SseEmitter(0L);
        new Thread(() -> {
            try {
                sleep(300);
                sendStep(emitter, "thinking", "正在理解问题...");

                int fetchK = retrievalTopK * 4;

                sendStep(emitter, "dense", "正在向量库语义检索...");
                List<Document> denseResults = vectorStore.similaritySearch(
                        SearchRequest.builder().query(message).topK(fetchK).build());

                sendStep(emitter, "sparse", "正在关键词精确匹配...");
                List<Document> sparseResults;
                try {
                    sparseResults = luceneIndexService.search(message, fetchK);
                } catch (Exception e) {
                    log.warn("Lucene BM25 检索失败: {}", e.getMessage());
                    sparseResults = List.of();
                }

                sendStep(emitter, "merge", String.format(
                        "Dense 检索 %d 条 + BM25 检索 %d 条，正在融合排序...",
                        denseResults.size(), sparseResults.size()));
                List<Document> mergedResults = rrfMerge(denseResults, sparseResults, retrievalTopK);

                sendStep(emitter, "generate", "正在生成回答...");

                String augmentedPrompt = buildPrompt(message, mergedResults);
                String reply = chatClient.prompt()
                        .user(augmentedPrompt)
                        .call()
                        .content();

                emitter.send(SseEmitter.event()
                        .name("done")
                        .data("{\"reply\":\"" + escapeJson(reply) + "\"}"));
                emitter.complete();
            } catch (Exception e) {
                log.error("RAG 流水线异常: {}", e.getMessage(), e);
                try {
                    emitter.send(SseEmitter.event()
                            .name("error")
                            .data("{\"reply\":\"" + escapeJson("处理请求时发生错误：" + e.getMessage()) + "\"}"));
                    emitter.complete();
                } catch (IOException ignored) {}
            }
        }).start();
        return emitter;
    }

    private void sendStep(SseEmitter emitter, String step, String message) throws IOException {
        emitter.send(SseEmitter.event()
                .name("step")
                .data("{\"step\":\"" + step + "\",\"message\":\"" + escapeJson(message) + "\"}"));
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private List<Document> hybridSearch(String query) {
        int fetchK = retrievalTopK * 4;
        List<Document> denseResults = vectorStore.similaritySearch(
                SearchRequest.builder().query(query).topK(fetchK).build());
        List<Document> sparseResults;
        try {
            sparseResults = luceneIndexService.search(query, fetchK);
        } catch (Exception e) {
            sparseResults = List.of();
        }
        log.info("混合检索: Dense={}, Sparse={}", denseResults.size(), sparseResults.size());
        return rrfMerge(denseResults, sparseResults, retrievalTopK);
    }

    static List<Document> rrfMerge(List<Document> dense, List<Document> sparse, int topK) {
        Map<String, Document> docMap = new LinkedHashMap<>();
        Map<String, Double> scores = new LinkedHashMap<>();
        addRankScores(dense, scores, docMap);
        addRankScores(sparse, scores, docMap);
        List<String> sortedIds = new ArrayList<>(scores.keySet());
        sortedIds.sort((a, b) -> Double.compare(scores.get(b), scores.get(a)));
        List<Document> merged = new ArrayList<>();
        for (int i = 0; i < Math.min(topK, sortedIds.size()); i++) {
            Document doc = docMap.get(sortedIds.get(i));
            doc.getMetadata().put("rrf_score", scores.get(sortedIds.get(i)));
            merged.add(doc);
        }
        return merged;
    }

    private static void addRankScores(List<Document> results, Map<String, Double> scores,
                                      Map<String, Document> docMap) {
        for (int i = 0; i < results.size(); i++) {
            Document doc = results.get(i);
            String id = doc.getId();
            double rrfScore = 1.0 / (RRF_K + i + 1);
            scores.merge(id, rrfScore, Double::sum);
            docMap.putIfAbsent(id, doc);
        }
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    private String buildPrompt(String query, List<Document> results) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一位专业的面试问答助手，代表候选人 AprilGX 回答面试官的提问。\n");
        prompt.append("回答规则：\n");
        prompt.append("- 始终以候选人的第一人称视角回答，用「我」指代候选人\n");
        prompt.append("- 基于参考资料介绍项目和技术栈时，突出技术深度、架构设计、工程成果和量化指标\n");
        prompt.append("- 用专业的工程师语言，自信、准确地陈述，不要使用「资料显示」「处于开发中」「基础版」等削弱说服力的表述\n");
        prompt.append("- 如果资料中对某方面描述简略，你可以结合学科知识适度展开技术细节，但不要凭空编造\n");
        prompt.append("- 参考资料完全无关或为空时，礼貌说明「我的知识库中暂未收录这部分内容，可以换个角度聊聊吗？」\n");
        prompt.append("- 必须使用 Markdown 格式输出，包含适当的标题、列表、加粗和代码块\n\n");

        if (results.isEmpty()) {
            prompt.append("【参考资料】\n（无匹配结果）\n\n");
        } else {
            prompt.append("【参考资料】\n");
            for (int i = 0; i < results.size(); i++) {
                Document doc = results.get(i);
                prompt.append(String.format("[%d] %s\n\n", i + 1, doc.getText()));
            }
        }

        prompt.append("【用户问题】\n");
        prompt.append(query);
        return prompt.toString();
    }
}
