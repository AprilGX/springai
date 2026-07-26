package com.example.knowledge.document.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 知识文档实体 —— 映射 MySQL 表 knowledge_document。
 *
 * <p>Lombok {@code @Data} 自动生成所有 getter / setter / toString / equals / hashCode，
 * 无需手写冗余样板代码。</p>
 */
@Data
@NoArgsConstructor
@TableName("knowledge_document")
public class KnowledgeDocument {

    @TableId
    private String id;

    @TableField("file_name")
    private String fileName;

    @TableField("file_type")
    private String fileType;

    @TableField("file_size")
    private long fileSize;

    @TableField("file_path")
    private String filePath;

    @TableField("status")
    private String status;

    @TableField("chunk_count")
    private int chunkCount;

    @TableField("error_message")
    private String errorMessage;

    @TableField("chunk_ids")
    private String chunkIds;

    @TableField("upload_time")
    private LocalDateTime uploadTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    /**
     * 新建文档时初始化 ID、状态和时间。
     */
    public KnowledgeDocument(String fileName, String filePath, long fileSize, String fileType) {
        this();
        this.id = UUID.randomUUID().toString();
        this.fileName = fileName;
        this.filePath = filePath;
        this.fileSize = fileSize;
        this.fileType = fileType;
        this.status = "UPLOADED";
        this.uploadTime = LocalDateTime.now();
        this.updateTime = LocalDateTime.now();
    }
}
