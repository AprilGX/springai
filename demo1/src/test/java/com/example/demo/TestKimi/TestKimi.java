package com.example.demo.TestKimi;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class TestKimi {

    @Test
    public void testKimi(@Autowired @Qualifier("openAiChatModel") ChatModel chatModel) {
        String content = chatModel.call("你是谁");
        System.out.println(content);
    }
}
