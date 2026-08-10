package com.example.knowledge.pipeline;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.apache.lucene.analysis.cn.smart.SmartChineseAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.document.Field;
import org.apache.lucene.document.StoredField;
import org.apache.lucene.document.TextField;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.index.Term;
import org.apache.lucene.queryparser.classic.MultiFieldQueryParser;
import org.apache.lucene.search.IndexSearcher;
import org.apache.lucene.search.ScoreDoc;
import org.apache.lucene.search.TopDocs;
import org.apache.lucene.store.FSDirectory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class LuceneIndexService {

    private static final Logger log = LoggerFactory.getLogger(LuceneIndexService.class);

    private final Path indexPath;
    private IndexWriter writer;
    private SmartChineseAnalyzer analyzer;

    public LuceneIndexService(@Value("${knowledge.lucene-dir:C:/springai-knowledge/lucene}") String luceneDir) {
        this.indexPath = Path.of(luceneDir);
    }

    @PostConstruct
    public void init() throws IOException {
        analyzer = new SmartChineseAnalyzer();
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        config.setOpenMode(IndexWriterConfig.OpenMode.CREATE_OR_APPEND);
        writer = new IndexWriter(FSDirectory.open(indexPath), config);
        log.info("Lucene 索引初始化完成: {}", indexPath);
    }

    @PreDestroy
    public void destroy() throws IOException {
        if (writer != null) {
            writer.close();
        }
        if (analyzer != null) {
            analyzer.close();
        }
    }

    public void add(List<org.springframework.ai.document.Document> chunks) throws IOException {
        for (org.springframework.ai.document.Document chunk : chunks) {
            String docId = (String) chunk.getMetadata().get("docId");
            if (docId == null) {
                continue;
            }

            Document luceneDoc = new Document();
            luceneDoc.add(new StoredField("chunkId", chunk.getId()));
            luceneDoc.add(new StoredField("docId", docId));
            luceneDoc.add(new StoredField("content", chunk.getText()));
            luceneDoc.add(new TextField("text", chunk.getText(), Field.Store.NO));
            writer.addDocument(luceneDoc);
        }
        writer.commit();
        log.info("Lucene 索引已添加 {} 个文档片段", chunks.size());
    }

    public List<org.springframework.ai.document.Document> search(String query, int topK) throws Exception {
        DirectoryReader reader = DirectoryReader.open(writer);
        IndexSearcher searcher = new IndexSearcher(reader);

        MultiFieldQueryParser parser = new MultiFieldQueryParser(new String[]{"text"}, analyzer);
        TopDocs topDocs = searcher.search(parser.parse(query), topK);

        List<org.springframework.ai.document.Document> results = new ArrayList<>();
        for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
            Document luceneDoc = searcher.storedFields().document(scoreDoc.doc);
            String chunkId = luceneDoc.get("chunkId");
            String content = luceneDoc.get("content");
            results.add(new org.springframework.ai.document.Document(
                    chunkId, content,
                    Map.of("bm25_score", scoreDoc.score)));
        }
        reader.close();
        return results;
    }

    public void deleteByDocId(String docId) throws IOException {
        writer.deleteDocuments(new Term("docId", docId));
        writer.commit();
        log.info("Lucene 索引已删除 docId: {}", docId);
    }

    public void commit() throws IOException {
        writer.commit();
    }
}
