package com.smartschedule.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartschedule.config.SmartScheduleProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 待办文本解析：优先调用 DeepSeek 大模型，未配置或失败时使用本地规则兜底
 */
@Slf4j
@Service
public class AiParseService {

    private static final Pattern DATE_PATTERN = Pattern.compile("(\\d{4})[-/年](\\d{1,2})[-/月](\\d{1,2})日?");
    private static final Pattern MONTH_DAY_PATTERN = Pattern.compile("(\\d{1,2})月(\\d{1,2})日");
    private static final Pattern WEEK_PATTERN = Pattern.compile("(?:周|星期)([一二三四五六日天])");
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2})[:点时](\\d{1,2})?");
    private static final Pattern LOCATION_PATTERN =
            Pattern.compile("(?:在|地点[:：])([\\u4e00-\\u9fa5A-Za-z0-9\\-]{2,15})");

    private static final String SYSTEM_PROMPT = """
            你是待办事项信息抽取助手。请从用户文本中抽取结构化待办，只输出 JSON，不要输出任何解释。
            JSON 字段：
            - title: 简洁的待办标题
            - description: 补充说明，没有则为空字符串
            - location: 地点，没有则为空字符串
            - startTime: 开始时间，格式 yyyy-MM-dd HH:mm:ss，没有则为空字符串
            - deadline: 截止时间，格式 yyyy-MM-dd HH:mm:ss，没有则为空字符串
            - tag: 只能从 学习/生活/工作/出行 中选一个
            - eventType: 会议/快递/课程/预约/缴费/面试/订票/其他
            - confidence: high 或 low（信息是否足够明确）
            """;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final SmartScheduleProperties properties;

    public AiParseService(RestTemplate restTemplate, ObjectMapper objectMapper,
                          SmartScheduleProperties properties) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public ParsedTodo parse(String text) {
        ParsedTodo parsed = null;
        if (StringUtils.hasText(properties.getAi().getDeepseek().getApiKey())) {
            parsed = parseByDeepSeek(text);
        } else {
            log.debug("未配置 DeepSeek API Key，使用本地规则解析");
        }
        if (parsed == null || !StringUtils.hasText(parsed.getTitle())) {
            parsed = parseByRule(text);
        }
        return parsed;
    }

    private ParsedTodo parseByDeepSeek(String text) {
        try {
            SmartScheduleProperties.Deepseek deepseek = properties.getAi().getDeepseek();
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("model", deepseek.getModel());
            payload.put("temperature", 0.1);
            payload.put("response_format", Map.of("type", "json_object"));
            payload.put("messages", List.of(
                    Map.of("role", "system", "content", SYSTEM_PROMPT),
                    Map.of("role", "user", "content", text)
            ));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(deepseek.getApiKey());
            HttpEntity<String> entity = new HttpEntity<>(objectMapper.writeValueAsString(payload), headers);

            String url = deepseek.getBaseUrl() + "/chat/completions";
            String response = restTemplate.postForObject(url, entity, String.class);
            if (!StringUtils.hasText(response)) {
                return null;
            }
            JsonNode root = objectMapper.readTree(response);
            String content = root.path("choices").path(0).path("message").path("content").asText("");
            if (!StringUtils.hasText(content)) {
                return null;
            }
            JsonNode node = objectMapper.readTree(content);

            ParsedTodo parsed = new ParsedTodo();
            parsed.setTitle(node.path("title").asText(""));
            parsed.setDescription(node.path("description").asText(""));
            parsed.setLocation(node.path("location").asText(""));
            parsed.setStartTime(parseDateTime(node.path("startTime").asText("")));
            parsed.setDeadline(parseDateTime(node.path("deadline").asText("")));
            parsed.setTag(normalizeTag(node.path("tag").asText("")));
            parsed.setEventType(node.path("eventType").asText("其他"));
            boolean high = "high".equalsIgnoreCase(node.path("confidence").asText("low"));
            parsed.setConfidence(high ? 1 : 2);
            parsed.setScore(high ? 0.9 : 0.45);
            return parsed;
        } catch (Exception e) {
            log.warn("DeepSeek 解析失败，回退本地规则: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 本地规则兜底解析
     */
    private ParsedTodo parseByRule(String text) {
        ParsedTodo parsed = new ParsedTodo();
        parsed.setTitle(buildTitle(text));
        parsed.setDescription(text);
        parsed.setLocation(detectLocation(text));
        parsed.setTag(detectTag(text));
        parsed.setEventType(detectEventType(text));

        LocalDateTime time = detectTime(text);
        parsed.setStartTime(time);
        parsed.setDeadline(time);

        boolean confident = time != null && StringUtils.hasText(parsed.getLocation());
        parsed.setConfidence(confident ? 1 : 2);
        parsed.setScore(confident ? 0.85 : 0.4);
        return parsed;
    }

    private String buildTitle(String text) {
        String trimmed = text.trim().replaceAll("\\s+", " ");
        int cut = trimmed.length();
        for (char c : new char[]{'，', ',', '。', ';', '；'}) {
            int idx = trimmed.indexOf(c);
            if (idx > 0 && idx < cut) {
                cut = idx;
            }
        }
        String title = trimmed.substring(0, Math.min(cut, 30));
        return StringUtils.hasText(title) ? title : "新待办";
    }

    private String detectLocation(String text) {
        Matcher matcher = LOCATION_PATTERN.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    private LocalDateTime detectTime(String text) {
        LocalDate today = LocalDate.now();
        LocalDate date = null;
        if (text.contains("后天")) {
            date = today.plusDays(2);
        } else if (text.contains("明天")) {
            date = today.plusDays(1);
        } else if (text.contains("今天") || text.contains("今晚")) {
            date = today;
        }

        Matcher dateMatcher = DATE_PATTERN.matcher(text);
        if (dateMatcher.find()) {
            date = safeDate(dateMatcher.group(1), dateMatcher.group(2), dateMatcher.group(3));
        } else {
            Matcher monthDayMatcher = MONTH_DAY_PATTERN.matcher(text);
            if (monthDayMatcher.find()) {
                date = safeDate(String.valueOf(today.getYear()), monthDayMatcher.group(1), monthDayMatcher.group(2));
            }
        }

        if (date == null) {
            Matcher weekMatcher = WEEK_PATTERN.matcher(text);
            if (weekMatcher.find()) {
                int target = switch (weekMatcher.group(1)) {
                    case "一" -> 1;
                    case "二" -> 2;
                    case "三" -> 3;
                    case "四" -> 4;
                    case "五" -> 5;
                    case "六" -> 6;
                    default -> 7;
                };
                int diff = (target - today.getDayOfWeek().getValue() + 7) % 7;
                date = today.plusDays(diff);
            }
        }

        Integer hour = null;
        int minute = 0;
        Matcher timeMatcher = TIME_PATTERN.matcher(text);
        if (timeMatcher.find()) {
            try {
                hour = Integer.parseInt(timeMatcher.group(1));
                if (timeMatcher.group(2) != null) {
                    minute = Integer.parseInt(timeMatcher.group(2));
                }
                if ((text.contains("下午") || text.contains("晚上") || text.contains("傍晚")) && hour < 12) {
                    hour += 12;
                }
            } catch (NumberFormatException ignored) {
                hour = null;
            }
        }
        if (date == null && hour == null) {
            return null;
        }
        LocalDate finalDate = date == null ? today : date;
        int finalHour = hour == null ? 9 : Math.min(hour, 23);
        int finalMinute = Math.min(minute, 59);
        return LocalDateTime.of(finalDate, LocalTime.of(finalHour, finalMinute));
    }

    private LocalDate safeDate(String year, String month, String day) {
        try {
            return LocalDate.of(Integer.parseInt(year), Integer.parseInt(month), Integer.parseInt(day));
        } catch (Exception e) {
            return null;
        }
    }

    private String detectTag(String text) {
        if (containsAny(text, "作业", "考试", "课程", "上课", "学习", "复习", "讲座", "论文")) {
            return "学习";
        }
        if (containsAny(text, "会议", "汇报", "面试", "项目", "加班", "方案", "评审")) {
            return "工作";
        }
        if (containsAny(text, "航班", "机场", "火车", "高铁", "酒店", "出差", "取票", "车站")) {
            return "出行";
        }
        return "生活";
    }

    private String detectEventType(String text) {
        if (containsAny(text, "会议", "开会")) {
            return "会议";
        }
        if (containsAny(text, "快递", "取件")) {
            return "快递";
        }
        if (containsAny(text, "课程", "上课", "讲座")) {
            return "课程";
        }
        if (containsAny(text, "预约", "挂号", "看诊")) {
            return "预约";
        }
        if (containsAny(text, "缴费", "交费", "付款")) {
            return "缴费";
        }
        if (text.contains("面试")) {
            return "面试";
        }
        if (containsAny(text, "订票", "车票", "机票")) {
            return "订票";
        }
        return "其他";
    }

    private String normalizeTag(String tag) {
        if (containsAny(tag, "学习", "生活", "工作", "出行")) {
            return tag.trim();
        }
        return "生活";
    }

    private boolean containsAny(String text, String... keywords) {
        if (text == null) {
            return false;
        }
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private LocalDateTime parseDateTime(String value) {
        if (!StringUtils.hasText(value) || "null".equalsIgnoreCase(value)) {
            return null;
        }
        String[] dateTimePatterns = {"yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm"};
        for (String pattern : dateTimePatterns) {
            try {
                return LocalDateTime.parse(value.trim(), DateTimeFormatter.ofPattern(pattern));
            } catch (Exception ignored) {
                // try next
            }
        }
        try {
            return LocalDate.parse(value.trim(), DateTimeFormatter.ISO_LOCAL_DATE).atTime(9, 0);
        } catch (Exception ignored) {
            return null;
        }
    }
}
