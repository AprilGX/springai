package com.example.demo.TestDeepseek;

import org.junit.jupiter.api.Test;
import org.springframework.ai.deepseek.DeepSeekChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

/**
 * @description:
 * @author: GX
 * @time: 2026/7/23 15:49
 */
@SpringBootTest
public class TestDeepseek {
    @Test
    public void testDeepseek(@Autowired DeepSeekChatModel deepSeekChatModel){
        String content = deepSeekChatModel.call("你是谁");
        System.out.println(content);
    }

    @Test
    public void TestDeepseekStream(@Autowired DeepSeekChatModel deepSeekChatModel){
        final int[] counter = {0}; // 计数器，记录触发了多少次
        deepSeekChatModel.stream("你是谁")
                .doOnNext(chunk -> {
                    counter[0]++;
                    System.out.print(chunk);               // 打印内容
                    System.out.flush();
                    //  关键：在末尾标记这是第几次触发，以及这个块多长
                    System.out.print("【第" + counter[0] + "块, 长度:" + chunk.length() + "】");
                    try {
                        Thread.sleep(200); // 放慢到 200ms，看得更清楚
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                })
                .blockLast();
    }
}
