package com.chatapp.websocket;

import java.time.Instant;

public record WebSocketErrorResponse(String error, String message, Instant timestamp) {

	public static WebSocketErrorResponse of(String message) {
		return new WebSocketErrorResponse("websocket_error", message, Instant.now());
	}
}
