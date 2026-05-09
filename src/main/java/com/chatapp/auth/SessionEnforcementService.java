package com.chatapp.auth;

import com.chatapp.websocket.WebSocketSessionRegistry;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SessionEnforcementService {

	private static final String SESSION_KEY_PREFIX = "session:";

	private final StringRedisTemplate redisTemplate;
	private final WebSocketSessionRegistry sessionRegistry;

	public void evictExistingSession(UUID userId, DeviceType deviceType) {
		String key = sessionKey(userId, deviceType);
		Boolean existed = redisTemplate.hasKey(key);
		if (Boolean.TRUE.equals(existed)) {
			sessionRegistry.sendForceLogout(userId, deviceType);
			redisTemplate.delete(key);
		}
	}

	private String sessionKey(UUID userId, DeviceType deviceType) {
		return SESSION_KEY_PREFIX + userId + ":" + deviceType.name();
	}
}
