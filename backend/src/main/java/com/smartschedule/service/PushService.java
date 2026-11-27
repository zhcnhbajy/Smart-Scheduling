package com.smartschedule.service;

import com.smartschedule.websocket.NotificationWebSocketHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 消息推送服务：优先 WebSocket，离线时走 UniPush（预留）
 */
@Slf4j
@Service
public class PushService {

    private final NotificationWebSocketHandler webSocketHandler;

    public PushService(NotificationWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
    }

    public void push(Long userId, String type, Object data) {
        Map<String, Object> message = new HashMap<>();
        message.put("type", type);
        message.put("data", data);
        message.put("time", LocalDateTime.now().toString());
        webSocketHandler.sendToUser(userId, message);
        // TODO 接入 UniPush 2.0 / 阿里云短信：用户离线时补充推送
        log.info("推送消息 userId={}, type={}", userId, type);
    }
}
