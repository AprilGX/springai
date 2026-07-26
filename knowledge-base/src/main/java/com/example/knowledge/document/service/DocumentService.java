package com.example.knowledge.document.service;

import com.example.knowledge.document.entity.KnowledgeDocument;
import com.example.knowledge.document.repository.DocumentRepository;
import com.example.knowledge.pipeline.EtlPipeline;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * 文档管理服务 —— 上传、存储、状态查询与删除。
 */
@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final EtlPipeline etlPipeline;
    private final VectorStore vectorStore;
    private final Path uploadDir;

    public DocumentService(DocumentRepository documentRepository,
                           EtlPipeline etlPipeline,
                           VectorStore vectorStore,
                           @Value("${knowledge.upload-dir}") String uploadDirPath) {
        this.documentRepository = documentRepository;
        this.etlPipeline = etlPipeline;
        this.vectorStore = vectorStore;
        this.uploadDir = Paths.get(uploadDirPath);
        initUploadDir();
    }

    private void initUploadDir() {
        try {
            Files.createDirectories(uploadDir);
        } catch (IOException e) {
            throw new RuntimeException("无法创建上传目录: " + uploadDir, e);
        }
    }

    /**
     * 上传单个文件并触发 ETL 处理。
     */
    public KnowledgeDocument upload(MultipartFile file) throws IOException {
        String originalName = file.getOriginalFilename();
        String storedName = UUID.randomUUID() + "_" + (originalName != null ? originalName : "unknown");
        Path targetPath = uploadDir.resolve(storedName);
        file.transferTo(targetPath.toFile());

        KnowledgeDocument doc = new KnowledgeDocument(
                originalName, targetPath.toString(), file.getSize(), extractExtension(originalName));
        documentRepository.insert(doc);

        etlPipeline.process(doc);
        documentRepository.updateById(doc);

        return doc;
    }

    public List<KnowledgeDocument> listAll() {
        return documentRepository.selectList(null);
    }

    public KnowledgeDocument getById(String id) {
        return documentRepository.selectById(id);
    }

    /**
     * 删除文档 —— 同步清理三层存储。
     */
    public void delete(String id) {
        KnowledgeDocument doc = documentRepository.selectById(id);
        if (doc == null) return;

        try {
            Files.deleteIfExists(Path.of(doc.getFilePath()));
        } catch (IOException ignored) {}

        String chunkIds = doc.getChunkIds();
        if (chunkIds != null && !chunkIds.isEmpty()) {
            List<String> ids = Arrays.asList(chunkIds.split(","));
            vectorStore.delete(ids);
        }

        documentRepository.deleteById(id);
    }

    private String extractExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) return "unknown";
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }
}
