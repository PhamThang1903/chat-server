package com.chatapp.auth;

import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

	private static final String TOKEN_KEY_PREFIX = "token:refresh:";
	private static final String TOKEN_INDEX_PREFIX = "token:refresh:index:";

	private final StringRedisTemplate redisTemplate;
	private final JwtProperties jwtProperties;

	public String issue(UUID userId, DeviceType deviceType) {
		String token = UUID.randomUUID().toString();
		Duration ttl = jwtProperties.refreshTokenTtl();
		String previousToken = redisTemplate.opsForValue().get(tokenKey(userId, deviceType));
		if (previousToken != null) {
			redisTemplate.delete(indexKey(previousToken));
		}
		redisTemplate.opsForValue().set(tokenKey(userId, deviceType), token, ttl);
		redisTemplate.opsForValue().set(indexKey(token), userId + ":" + deviceType.name(), ttl);
		return token;
	}

	public RefreshTokenRecord rotate(String refreshToken) {
		String indexValue = redisTemplate.opsForValue().get(indexKey(refreshToken));
		if (indexValue == null) {
			throw new InvalidTokenException("Invalid refresh token");
		}

		String[] parts = indexValue.split(":", 2);
		UUID userId = UUID.fromString(parts[0]);
		DeviceType deviceType = DeviceType.valueOf(parts[1]);
		String storedToken = redisTemplate.opsForValue().get(tokenKey(userId, deviceType));
		if (!refreshToken.equals(storedToken)) {
			throw new InvalidTokenException("Invalid refresh token");
		}

		redisTemplate.delete(indexKey(refreshToken));
		String nextToken = issue(userId, deviceType);
		return new RefreshTokenRecord(userId, deviceType, nextToken);
	}

	public void revoke(UUID userId, DeviceType deviceType) {
		String token = redisTemplate.opsForValue().get(tokenKey(userId, deviceType));
		redisTemplate.delete(tokenKey(userId, deviceType));
		if (token != null) {
			redisTemplate.delete(indexKey(token));
		}
	}

	private String tokenKey(UUID userId, DeviceType deviceType) {
		return TOKEN_KEY_PREFIX + userId + ":" + deviceType.name();
	}

	private String indexKey(String token) {
		return TOKEN_INDEX_PREFIX + token;
	}
}
