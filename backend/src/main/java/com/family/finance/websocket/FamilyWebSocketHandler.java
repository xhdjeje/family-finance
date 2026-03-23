package com.family.finance.websocket;

import cn.hutool.json.JSONUtil;
import com.family.finance.config.JwtTokenProvider;
import com.family.finance.entity.User;
import com.family.finance.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Slf4j
@Component
public class FamilyWebSocketHandler extends TextWebSocketHandler {

    private final JwtTokenProvider tokenProvider;
    private final UserMapper userMapper;

    // 存储每个家庭的WebSocket会话
    private static final Map<Long, CopyOnWriteArraySet<WebSocketSession>> familySessions = new ConcurrentHashMap<>();

    // 存储会话与用户信息的映射
    private static final Map<String, SessionInfo> sessionInfoMap = new ConcurrentHashMap<>();

    public FamilyWebSocketHandler(JwtTokenProvider tokenProvider, UserMapper userMapper) {
        this.tokenProvider = tokenProvider;
        this.userMapper = userMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // 从URL中获取token和家庭ID
        Long familyId = extractFamilyId(session);
        String token = extractToken(session);

        if (familyId == null || token == null || !tokenProvider.validateToken(token)) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        Long userId = tokenProvider.getUserIdFromToken(token);
        User user = userMapper.selectById(userId);

        if (user == null) {
            session.close(CloseStatus.NOT_ACCEPTABLE);
            return;
        }

        // 存储会话信息
        SessionInfo info = new SessionInfo();
        info.setFamilyId(familyId);
        info.setUserId(userId);
        info.setUsername(user.getUsername());
        sessionInfoMap.put(session.getId(), info);

        // 添加到家庭会话集合
        familySessions.computeIfAbsent(familyId, k -> new CopyOnWriteArraySet<>()).add(session);

        log.info("WebSocket连接建立: 用户={}, 家庭={}", user.getUsername(), familyId);

        // 发送连接成功消息
        sendMessage(session, WebSocketMessage.connected("连接成功"));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        log.debug("收到消息: {}", payload);

        try {
            WebSocketMessage wsMessage = JSONUtil.toBean(payload, WebSocketMessage.class);
            SessionInfo info = sessionInfoMap.get(session.getId());

            if (info == null) {
                return;
            }

            // 根据消息类型处理
            switch (wsMessage.getType()) {
                case "ping":
                    sendMessage(session, WebSocketMessage.pong());
                    break;
                case "transaction_update":
                case "budget_alert":
                case "member_join":
                    // 广播给家庭其他成员
                    broadcastToFamily(info.getFamilyId(), wsMessage, session.getId());
                    break;
                default:
                    log.warn("未知消息类型: {}", wsMessage.getType());
            }
        } catch (Exception e) {
            log.error("处理消息失败", e);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        SessionInfo info = sessionInfoMap.remove(session.getId());
        if (info != null) {
            CopyOnWriteArraySet<WebSocketSession> sessions = familySessions.get(info.getFamilyId());
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    familySessions.remove(info.getFamilyId());
                }
            }
            log.info("WebSocket连接关闭: 用户={}, 家庭={}", info.getUsername(), info.getFamilyId());
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket传输错误", exception);
    }

    /**
     * 向指定家庭广播消息
     */
    public void broadcastToFamily(Long familyId, WebSocketMessage message) {
        broadcastToFamily(familyId, message, null);
    }

    /**
     * 向指定家庭广播消息（排除指定会话）
     */
    private void broadcastToFamily(Long familyId, WebSocketMessage message, String excludeSessionId) {
        CopyOnWriteArraySet<WebSocketSession> sessions = familySessions.get(familyId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }

        String json = JSONUtil.toJsonStr(message);
        TextMessage textMessage = new TextMessage(json);

        for (WebSocketSession session : sessions) {
            if (excludeSessionId != null && session.getId().equals(excludeSessionId)) {
                continue;
            }
            try {
                session.sendMessage(textMessage);
            } catch (IOException e) {
                log.error("发送消息失败", e);
            }
        }
    }

    /**
     * 发送消息给指定会话
     */
    private void sendMessage(WebSocketSession session, WebSocketMessage message) throws IOException {
        String json = JSONUtil.toJsonStr(message);
        session.sendMessage(new TextMessage(json));
    }

    /**
     * 从URL中提取家庭ID
     */
    private Long extractFamilyId(WebSocketSession session) {
        try {
            URI uri = session.getUri();
            if (uri == null) return null;
            String path = uri.getPath();
            String[] parts = path.split("/");
            if (parts.length >= 4) {
                return Long.parseLong(parts[3]);
            }
        } catch (Exception e) {
            log.error("提取家庭ID失败", e);
        }
        return null;
    }

    /**
     * 从URL参数中提取token
     */
    private String extractToken(WebSocketSession session) {
        try {
            URI uri = session.getUri();
            if (uri == null) return null;
            String query = uri.getQuery();
            if (query != null && query.startsWith("token=")) {
                return query.substring(6);
            }
        } catch (Exception e) {
            log.error("提取token失败", e);
        }
        return null;
    }

    // 会话信息内部类
    private static class SessionInfo {
        private Long familyId;
        private Long userId;
        private String username;

        public Long getFamilyId() { return familyId; }
        public void setFamilyId(Long familyId) { this.familyId = familyId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
    }
}
