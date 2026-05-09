package com.chatapp.message;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.message")
public record MessageProperties(long ttlDays) {

	public Duration ttl() {
		return Duration.ofDays(ttlDays);
	}
}
