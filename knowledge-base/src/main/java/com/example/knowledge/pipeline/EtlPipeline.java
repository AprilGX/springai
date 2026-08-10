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

@Component
public class EtlPipeline {

    private static final Logger log = LoggerFactory.getLogger(EtlPipeline.class);

    private final DocumentReaderService readerService;
    private final TextSplitterService splitterService;
    private final VectorStore vectorStore;
    private final LuceneIndexService luceneIndexService;

    @Value("${knowledge.chunk-size:800}")
    private int chunkSize;

    @Value("${knowledge.chunk-overlap:100}")
    private int chunkOverlap;

    public EtlPipeline(DocumentReaderService readerService,
                       TextSplitterService splitterService,
                       VectorStore vectorStore,
                       LuceneIndexService luceneIndexService) {
        this.readerService = readerService;
        this.splitterService = splitterService;
        this.vectorStore = vectorStore;
        this.luceneIndexService = luceneIndexService;
    }

    public void process(KnowledgeDocument docEntity) {
        try {
            docEntity.setStatus("PARSING");
            List<Document> documents = readerService.read(docEntity.getFilePath());

            docEntity.setStatus("SPLITTING");
            List<Document> chunks = splitterService.split(documents, chunkSize, chunkOverlap);

            for (Document chunk : chunks) {
                chunk.getMetadata().put("docId", docEntity.getId());
            }

            docEntity.setStatus("EMBEDDING");
            vectorStore.add(chunks);

            luceneIndexService.add(chunks);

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
