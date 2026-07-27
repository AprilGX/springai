package com.example.knowledge.rag.service;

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

import java.util.List;

/**
 * RAG 对话服务 —— 检索增强生成的核心编排层。
 *
 * <p>流程：向量检索 → Prompt 增强 → LLM 生成。
 * 向量检索与嵌入由 Milvus 内部完成，使用阿里百炼 Embedding。</p>
 */
@Service
public class RagChatService {

    private static final Logger log = LoggerFactory.getLogger(RagChatService.class);

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    @Value("${knowledge.retrieval-top-k:5}")
    private int retrievalTopK;

    public RagChatService(@Qualifier("deepSeekChatModel") ChatModel chatModel,
                          VectorStore vectorStore) {
        this.chatClient = ChatClient.builder(chatModel).build();
        this.vectorStore = vectorStore;
    }

    /**
     * 执行 RAG 增强对话。
     *
     * @param message 用户问题
     * @return LLM 基于检索结果生成的回答
     */
    public String chat(String message) {
        // Step 1 + 2: Milvus 内部向量化查询文本并检索 Top-K 相似片段
        List<Document> searchResults = vectorStore.similaritySearch(
                SearchRequest.builder().query(message).topK(retrievalTopK).build());

        if (log.isDebugEnabled()) {
            log.debug("检索到 {} 个相关片段", searchResults.size());
        }

        // Step 3: 组装增强 Prompt
        String augmentedPrompt = buildPrompt(message, searchResults);

        // Step 4: 调用 LLM 生成回答
        return chatClient.prompt()
                .user(augmentedPrompt)
                .call()
                .content();
    }

    /**
     * 构建增强 Prompt —— 将检索到的上下文片段注入 Prompt，
     * 指示 LLM 基于这些资料回答。
     */
    private String buildPrompt(String query, List<Document> results) {
        StringBuilder prompt = new StringBuilder();

        prompt.append("你是一个智能问答助手，请参考以下资料回答用户问题。\n");
        prompt.append("回答规则：\n");
        prompt.append("- 优先基于参考资料回答，并注明使用到了哪些参考片段\n");
        prompt.append("- 参考资料信息不足时，可以结合你自己的知识进行补充，但需明确区分「资料显示」和「基于我的知识推断」\n");
        prompt.append("- 参考资料完全不相关或为空时，用自己的知识直接回答\n\n");

        if (results.isEmpty()) {
            prompt.append("【参考资料】\n（无匹配结果）\n\n");
        } else {
            prompt.append("【参考资料】\n");
            for (int i = 0; i < results.size(); i++) {
                Document doc = results.get(i);
                Object score = doc.getMetadata().getOrDefault("distance", "N/A");
                prompt.append(String.format("[%d] (距离: %s) %s\n\n", i + 1, score, doc.getText()));
            }
        }

        prompt.append("【用户问题】\n");
        prompt.append(query);

        return prompt.toString();
    }
}
