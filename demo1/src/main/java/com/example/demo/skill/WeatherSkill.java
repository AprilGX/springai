package com.example.demo.skill;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class WeatherSkill {

    @Tool(description = "查询指定城市的天气状况")
    public String getWeather(@ToolParam(description = "城市名称，例如：Beijing、Shanghai") String city) {
        return city + " 天气：晴，气温 22°C ~ 28°C，湿度 45%，风力 2 级";
    }

    @Tool(description = "查询指定城市未来3天的天气预报")
    public String getWeatherForecast(@ToolParam(description = "城市名称") String city) {
        return city + " 未来三天预报：\n"
                + "- 明天：多云，18°C ~ 26°C\n"
                + "- 后天：小雨，16°C ~ 22°C\n"
                + "- 大后天：晴，20°C ~ 30°C";
    }
}
