package com.chatapp.websocket;

import java.time.Instant;

public record SystemEvent(String type, String reason, Instant timestamp) {

	public static SystemEvent forceLogout() {
		return new SystemEvent("FORCE_LOGOUT", "NEW_LOGIN_SAME_DEVICE_TYPE", Instant.now());
	}
}
