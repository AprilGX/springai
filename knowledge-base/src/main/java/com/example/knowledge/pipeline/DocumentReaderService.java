package com.example.knowledge.pipeline;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 文档读取服务 —— 利用 Apache Tika 从多种文件格式中提取纯文本。
 *
 * <p>支持 PDF、Word (.doc/.docx)、Excel、PPT、HTML、TXT、Markdown 等。
 * Tika 负责解析每一个页/段落，返回 Spring AI 的 {@link Document} 列表，
 * 每个 Document 携带文本内容及来源元信息（页码、作者等）。</p>
 */
@Component
public class DocumentReaderService {

    /**
     * 读取文件并返回解析后的文档列表。
     *
     * @param filePath 文件的绝对路径
     * @return Tika 解析得到的 Document 列表
     */
    public List<Document> read(String filePath) {
        FileSystemResource resource = new FileSystemResource(filePath);
        TikaDocumentReader reader = new TikaDocumentReader(resource);
        return reader.read();
    }
}
