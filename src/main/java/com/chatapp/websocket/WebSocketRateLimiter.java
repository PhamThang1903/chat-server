package com.chatapp.websocket;

import com.chatapp.common.BadRequestException;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WebSocketRateLimiter {

	private static final int MAX_MESSAGES_PER_MINUTE = 60;
	private static final Duration WINDOW = Duration.ofMinutes(1);

	private final StringRedisTemplate redisTemplate;

	public void checkMessageSend(UUID userId) {
		String key = "rate:" + userId;
		Long count = redisTemplate.opsForValue().increment(key);
		if (count != null && count == 1) {
			redisTemplate.expire(key, WINDOW);
		}
		if (count != null && count > MAX_MESSAGES_PER_MINUTE) {
			throw new BadRequestException("Message rate limit exceeded");
		}
	}
}
