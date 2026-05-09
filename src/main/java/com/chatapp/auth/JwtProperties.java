package com.chatapp.auth;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
		String privateKeyPath,
		String publicKeyPath,
		long accessTokenTtlMinutes,
		long refreshTokenTtlDays) {

	public Duration accessTokenTtl() {
		return Duration.ofMinutes(accessTokenTtlMinutes);
	}

	public Duration refreshTokenTtl() {
		return Duration.ofDays(refreshTokenTtlDays);
	}
}
