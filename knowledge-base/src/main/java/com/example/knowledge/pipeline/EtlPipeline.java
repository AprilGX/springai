package com.example.knowledge.pipeline;

import com.example.knowledge.document.entity.KnowledgeDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * ETL 流水线 —— 原始文档 → 可检索的向量化片段。
 *
 * <p>阶段：解析 → 分片 → 打标 → 写入 Milvus 向量库。</p>
 * <p>向量化由 MilvusVectorStore 内部完成，使用阿里百炼 Embedding。</p>
 */
@Component
public class EtlPipeline {

    private static final Logger log = LoggerFactory.getLogger(EtlPipeline.class);

    private final DocumentReaderService readerService;
    private final TextSplitterService splitterService;
    private final VectorStore vectorStore;

    @Value("${knowledge.chunk-size:800}")
    private int chunkSize;

    @Value("${knowledge.chunk-overlap:100}")
    private int chunkOverlap;

    public EtlPipeline(DocumentReaderService readerService,
                       TextSplitterService splitterService,
                       VectorStore vectorStore) {
        this.readerService = readerService;
        this.splitterService = splitterService;
        this.vectorStore = vectorStore;
    }

    /**
     * 执行完整 ETL 流程，结束后回填 chunkIds 到实体。
     */
    public void process(KnowledgeDocument docEntity) {
        try {
            // 阶段 1：解析
            docEntity.setStatus("PARSING");
            List<Document> documents = readerService.read(docEntity.getFilePath());

            // 阶段 2：分片
            docEntity.setStatus("SPLITTING");
            List<Document> chunks = splitterService.split(documents, chunkSize, chunkOverlap);

            // 阶段 3：打标 —— 每个分片携带源文档 ID
            for (Document chunk : chunks) {
                chunk.getMetadata().put("docId", docEntity.getId());
            }

            // 阶段 4：写入 Milvus（内部自动调用 Embedding）
            docEntity.setStatus("EMBEDDING");
            vectorStore.add(chunks);

            // 记录分片 ID 列表，用于删除时同步清理向量库
            String chunkIds = chunks.stream()
                    .map(Document::getId)
                    .collect(Collectors.joining(","));
            docEntity.setChunkIds(chunkIds);
            docEntity.setChunkCount(chunks.size());
            docEntity.setStatus("COMPLETED");
        } catch (Exception e) {
            log.error("ETL 处理失败: docId={}, fileName={}", docEntity.getId(), docEntity.getFileName(), e);
            docEntity.setStatus("FAILED");
            docEntity.setErrorMessage(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}
