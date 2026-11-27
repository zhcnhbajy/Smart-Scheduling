package com.smartschedule.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 项目自定义配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "smart-schedule")
public class SmartScheduleProperties {

    private Sms sms = new Sms();
    private Ai ai = new Ai();
    private MapConfig map = new MapConfig();
    private Reminder reminder = new Reminder();

    @Data
    public static class Sms {
        private boolean devMode = true;
        private long expireSeconds = 300;
    }

    @Data
    public static class Ai {
        private Deepseek deepseek = new Deepseek();
    }

    @Data
    public static class Deepseek {
        private String baseUrl = "https://api.deepseek.com";
        private String apiKey;
        private String model = "deepseek-chat";
        private long timeoutMillis = 15000;
    }

    @Data
    public static class MapConfig {
        private Amap amap = new Amap();
    }

    @Data
    public static class Amap {
        private String key;
    }

    @Data
    public static class Reminder {
        private int defaultOffsetMinutes = 15;
        private long scanIntervalMillis = 60000;
    }
}
