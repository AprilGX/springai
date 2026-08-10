package com.example.knowledge.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/nacos-test")
@RefreshScope
public class NacosTestController {

    @Value("${milvus-cloud.uri:NOT-FOUND}")
    private String milvusUri;

    @Value("${milvus-cloud.token:NOT-FOUND}")
    private String milvusToken;

    @Value("${milvus-cloud.collection-name:NOT-FOUND}")
    private String collectionName;

    @GetMapping
    public String test() {
        return "milvus-cloud.uri = " + milvusUri + "\n" +
                "milvus-cloud.token = " + milvusToken + "\n" +
                "milvus-cloud.collection-name = " + collectionName;
    }

    @Value("${test.simple:NOT-FOUND}")
    private String testSimple;
}