package com.example.knowledge.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.*;

@Component
public class ZillizRestVectorStore implements VectorStore {

    private static final Logger log = LoggerFactory.getLogger(ZillizRestVectorStore.class);

    private final RestClient restClient;
    private final EmbeddingModel embeddingModel;
    private final String collectionName;
    private final ObjectMapper objectMapper;

    public ZillizRestVectorStore(
            @Value("${milvus-cloud.uri}") String uri,
            @Value("${milvus-cloud.token}") String token,
            @Value("${milvus-cloud.collection-name}") String collectionName,
            EmbeddingModel embeddingModel) {
        this.restClient = RestClient.builder()
                .baseUrl(uri)
                .defaultHeader("Authorization", "Bearer " + token)
                .build();
        this.embeddingModel = embeddingModel;
        this.collectionName = collectionName;
        this.objectMapper = new ObjectMapper();
        log.info("ZillizRestVectorStore initialized for collection: {}", collectionName);
    }

    @Override
    public void add(List<Document> documents) {
        if (documents.isEmpty()) return;

        List<Map<String, Object>> entities = new ArrayList<>();
        for (Document doc : documents) {
            List<Double> embedding = new ArrayList<>();
            float[] vec = embeddingModel.embed(doc.getText());
            for (float f : vec) {
                embedding.add((double) f);
            }
            Map<String, Object> entity = new LinkedHashMap<>();
            entity.put("doc_id", doc.getId());
            entity.put("embedding", embedding);
            entity.put("content", doc.getText());
            entity.put("metadata", doc.getMetadata());
            entities.add(entity);
        }

        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("collectionName", collectionName);
            body.put("data", entities);

            String response = restClient.post()
                    .uri("/v2/vectordb/entities/insert")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode json = objectMapper.readTree(response);
            if (json.get("code").asInt() != 0) {
                throw new RuntimeException("Insert failed: " + response);
            }
            log.info("Inserted {} entities", entities.size());
        } catch (Exception e) {
            throw new RuntimeException("Failed to insert: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Document> similaritySearch(SearchRequest request) {
        List<Double> queryVector = new ArrayList<>();
        float[] vec = embeddingModel.embed(request.getQuery());
        for (float f : vec) {
            queryVector.add((double) f);
        }
        
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("collectionName", collectionName);
            body.put("data", List.of(queryVector));
            body.put("annsField", "embedding");
            body.put("limit", request.getTopK());
            body.put("outputFields", List.of("content", "doc_id"));

            String response = restClient.post()
                    .uri("/v2/vectordb/entities/search")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode json = objectMapper.readTree(response);
            if (json.get("code").asInt() != 0) {
                throw new RuntimeException("Search failed: " + response);
            }

            List<Document> results = new ArrayList<>();
            for (JsonNode item : json.get("data")) {
                String content = item.has("content") ? item.get("content").asText() : "";
                String docId = item.has("doc_id") ? item.get("doc_id").asText() : null;
                Document doc = new Document(docId, content, Map.of("distance", item.get("distance").asDouble()));
                results.add(doc);
            }
            return results;

        } catch (Exception e) {
            throw new RuntimeException("Search failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(List<String> idList) {
    }

    @Override
    public void delete(org.springframework.ai.vectorstore.filter.Filter.Expression filterExpression) {
    }
}
