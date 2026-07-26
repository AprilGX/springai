package com.example.demo.service;

import com.example.demo.skill.DateTimeSkill;
import com.example.demo.skill.WeatherSkill;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final ChatClient deepseekClient;
    private final ChatClient kimiClient;

    public ChatService(@Qualifier("deepSeekChatModel") ChatModel deepseekModel,
                       @Qualifier("openAiChatModel") ChatModel kimiModel,
                       WeatherSkill weatherSkill,
                       DateTimeSkill dateTimeSkill) {
        this.deepseekClient = ChatClient.builder(deepseekModel)
                .defaultTools(weatherSkill, dateTimeSkill)
                .build();
        this.kimiClient = ChatClient.builder(kimiModel)
                .defaultTools(weatherSkill, dateTimeSkill)
                .build();
    }

    public String chat(String model, String message) {
        ChatClient client = switch (model) {
            case "deepseek" -> deepseekClient;
            case "kimi" -> kimiClient;
            default -> kimiClient;
        };
        return client.prompt()
                .user(message)
                .call()
                .content();
    }
}
