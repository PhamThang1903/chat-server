package com.chatapp.message;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SequenceService {

	private static final String SEQUENCE_KEY_PREFIX = "seq:";

	private final StringRedisTemplate redisTemplate;

	public long next(UUID conversationId) {
		Long value = redisTemplate.opsForValue().increment(SEQUENCE_KEY_PREFIX + conversationId);
		if (value == null) {
			throw new IllegalStateException("Redis did not return a sequence value");
		}
		return value;
	}
}
