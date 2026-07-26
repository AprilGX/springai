package com.example.knowledge.document.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.knowledge.document.entity.KnowledgeDocument;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档元信息 Mapper —— 基于 MyBatis Plus，数据存于 MySQL。
 */
@Mapper
public interface DocumentRepository extends BaseMapper<KnowledgeDocument> {
}
