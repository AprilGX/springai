package com.example.knowledge.document.controller;

import com.example.knowledge.document.entity.KnowledgeDocument;
import com.example.knowledge.document.service.DocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 文档管理 REST 控制器 —— 提供上传、列表、删除接口。
 */
@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    /** 上传单个文档 */
    @PostMapping("/upload")
    public ResponseEntity<KnowledgeDocument> upload(@RequestParam("file") MultipartFile file) throws IOException {
        KnowledgeDocument doc = documentService.upload(file);
        return ResponseEntity.ok(doc);
    }

    /** 列出所有文档 */
    @GetMapping
    public ResponseEntity<List<KnowledgeDocument>> list() {
        return ResponseEntity.ok(documentService.listAll());
    }

    /** 查看单个文档详情 */
    @GetMapping("/{id}")
    public ResponseEntity<KnowledgeDocument> get(@PathVariable String id) {
        KnowledgeDocument doc = documentService.getById(id);
        if (doc == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(doc);
    }

    /** 删除文档（同时删除源文件） */
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable String id) {
        documentService.delete(id);
        return ResponseEntity.ok(Map.of("message", "删除成功"));
    }
}
