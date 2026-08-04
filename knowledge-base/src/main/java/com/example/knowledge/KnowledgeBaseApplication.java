package com.example.knowledge;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

@SpringBootApplication
@MapperScan("com.example.knowledge.document.repository")
public class KnowledgeBaseApplication {

    public static void main(String[] args) {
        SpringApplication.run(KnowledgeBaseApplication.class, args);
    }

    @Bean
    public CommandLineRunner checkConfig(Environment env) {
        return args -> {
            System.out.println("========== Nacos 配置加载验证 ==========");
            System.out.println("milvus-cloud.uri: " + env.getProperty("milvus-cloud.uri"));
            System.out.println("milvus-cloud.token: " + env.getProperty("milvus-cloud.token"));
            System.out.println("spring.datasource.username: " + env.getProperty("spring.datasource.username"));
            System.out.println("=========================================");
        };
    }
}