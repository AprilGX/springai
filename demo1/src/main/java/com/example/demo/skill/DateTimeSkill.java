package com.example.demo.skill;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Component
public class DateTimeSkill {

    @Tool(description = "获取当前日期和时间")
    public String getCurrentDateTime() {
        LocalDateTime now = LocalDateTime.now();
        return now.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日 HH:mm:ss"));
    }

    @Tool(description = "获取今天是星期几")
    public String getDayOfWeek() {
        LocalDateTime now = LocalDateTime.now();
        String[] weekDays = {"星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日"};
        int dayIndex = now.getDayOfWeek().getValue() - 1;
        return weekDays[dayIndex];
    }

    @Tool(description = "计算指定天数之后的日期")
    public String addDays(
            @ToolParam(description = "要增加的天数") int days) {
        LocalDateTime future = LocalDateTime.now().plusDays(days);
        return days + "天后的日期是：" + future.format(DateTimeFormatter.ofPattern("yyyy年MM月dd日"));
    }
}
