package com.chatapp.websocket;

import com.chatapp.auth.ChatPrincipal;
import com.chatapp.auth.DeviceType;
import com.chatapp.metrics.ChatMetrics;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class WebSocketSessionRegistry {

	private static final Duration SESSION_TTL = Duration.ofMinutes(30);
	private static final String SESSION_KEY_PREFIX = "session:";

	private final StringRedisTemplate redisTemplate;
	private final SimpMessagingTemplate messagingTemplate;
	private final ChatMetrics chatMetrics;

	@Value("${app.node-id:local}")
	private String nodeId;

	public WebSocketSessionRegistry(
			StringRedisTemplate redisTemplate,
			@Lazy SimpMessagingTemplate messagingTemplate,
			ChatMetrics chatMetrics) {
		this.redisTemplate = redisTemplate;
		this.messagingTemplate = messagingTemplate;
		this.chatMetrics = chatMetrics;
	}

	public void register(ChatPrincipal principal, String socketId) {
		String key = sessionKey(principal.userId(), principal.deviceType());
		Map<Object, Object> existing = redisTemplate.opsForHash().entries(key);
		String existingSocketId = value(existing, "socketId");
		if (existingSocketId != null && !existingSocketId.equals(socketId)) {
			sendForceLogout(principal.userId(), principal.deviceType(), existingSocketId);
			redisTemplate.delete(key);
			chatMetrics.websocketSessionUnregistered(principal.deviceType());
		}

		redisTemplate.opsForHash().putAll(key, Map.of(
				"userId", principal.userId().toString(),
				"deviceType", principal.deviceType().name(),
				"nodeId", nodeId,
				"socketId", socketId));
		redisTemplate.expire(key, SESSION_TTL);
		chatMetrics.websocketSessionRegistered(principal.deviceType());
		log.debug("Registered {} WebSocket session {} for user {}", principal.deviceType(), socketId, principal.userId());
	}

	public void unregister(ChatPrincipal principal, String socketId) {
		String key = sessionKey(principal.userId(), principal.deviceType());
		String currentSocketId = value(redisTemplate.opsForHash().entries(key), "socketId");
		if (socketId.equals(currentSocketId)) {
			redisTemplate.delete(key);
			chatMetrics.websocketSessionUnregistered(principal.deviceType());
			log.debug("Unregistered {} WebSocket session {} for user {}", principal.deviceType(), socketId, principal.userId());
		}
	}

	public void refresh(ChatPrincipal principal) {
		redisTemplate.expire(sessionKey(principal.userId(), principal.deviceType()), SESSION_TTL);
	}

	public List<DeviceSession> activeSessions(UUID userId) {
		List<DeviceSession> sessions = new ArrayList<>();
		for (DeviceType deviceType : DeviceType.values()) {
			Map<Object, Object> values = redisTemplate.opsForHash().entries(sessionKey(userId, deviceType));
			String socketId = value(values, "socketId");
			if (socketId != null) {
				sessions.add(new DeviceSession(userId, deviceType, value(values, "nodeId"), socketId));
			}
		}
		return sessions;
	}

	public boolean hasActiveSession(UUID userId, DeviceType deviceType) {
		return Boolean.TRUE.equals(redisTemplate.hasKey(sessionKey(userId, deviceType)));
	}

	public void sendToSession(UUID userId, String socketId, String destination, Object payload) {
		SimpMessageHeaderAccessor headers = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
		headers.setSessionId(socketId);
		headers.setLeaveMutable(true);
		messagingTemplate.convertAndSendToUser(userId.toString(), destination, payload, headers.getMessageHeaders());
	}

	public void sendForceLogout(UUID userId, DeviceType deviceType) {
		String socketId = value(redisTemplate.opsForHash().entries(sessionKey(userId, deviceType)), "socketId");
		if (socketId != null) {
			sendForceLogout(userId, deviceType, socketId);
		}
	}

	private void sendForceLogout(UUID userId, DeviceType deviceType, String socketId) {
		try {
			sendToSession(userId, socketId, "/queue/system", SystemEvent.forceLogout());
			chatMetrics.forceLogout(deviceType);
			log.info("Sent FORCE_LOGOUT to {} session {} for user {}", deviceType, socketId, userId);
		}
		catch (RuntimeException ex) {
			log.warn("Unable to send FORCE_LOGOUT to {} session {} for user {}", deviceType, socketId, userId, ex);
		}
	}

	private String sessionKey(UUID userId, DeviceType deviceType) {
		return SESSION_KEY_PREFIX + userId + ":" + deviceType.name();
	}

	private String value(Map<Object, Object> values, String key) {
		Object value = values.get(key);
		return value == null ? null : value.toString();
	}
}
