package com.example.knowledge.pipeline;

import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 文本分片服务 —— 将长文档切分为固定大小的文本块。
 *
 * <p>使用 Spring AI 内置的 {@link TokenTextSplitter}，按 token 数切分。
 * 两块之间保留 overlap（重叠区域），避免关键信息被切断在分片边界上。</p>
 *
 * <p>分片原则：</p>
 * <ul>
 *   <li>{@code chunkSize}：每块的目标 token 数，超出则切分</li>
 *   <li>{@code chunkOverlap}：相邻两块的重叠 token 数</li>
 *   <li>切分遵循句子边界（句号、换行等），尽量不切断语义</li>
 *   <li>每个分片携带原始文档的元信息（文件名、页号等），供检索时溯源</li>
 * </ul>
 */
@Component
public class TextSplitterService {

    /**
     * 对 Document 列表进行分片。
     *
     * @param documents    待分片的 Document 列表
     * @param chunkSize    每块目标 token 数
     * @param chunkOverlap 相邻块重叠 token 数
     * @return 分片后的 Document 列表
     */
    public List<Document> split(List<Document> documents, int chunkSize, int chunkOverlap) {
        TokenTextSplitter splitter = new TokenTextSplitter(chunkSize, chunkOverlap, 5, 10000, true,
                List.of('。', '.', '！', '!', '？', '?', '\n'));
        return splitter.apply(documents);
    }
}
