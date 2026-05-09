package com.chatapp.kafka;

import com.chatapp.message.MessageResponse;
import com.chatapp.message.MessageStatus;
import com.chatapp.message.MessageType;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record MessageEvent(
		UUID id,
		String clientTempId,
		UUID conversationId,
		UUID senderId,
		MessageType type,
		String content,
		Map<String, Object> metadata,
		long sequenceNumber,
		MessageStatus status,
		UUID replyToId,
		Instant createdAt,
		Instant expiresAt) {

	public static MessageEvent from(MessageResponse response) {
		return new MessageEvent(
				response.id(),
				response.clientTempId(),
				response.conversationId(),
				response.senderId(),
				response.type(),
				response.content(),
				response.metadata(),
				response.sequenceNumber(),
				response.status(),
				response.replyToId(),
				response.createdAt(),
				response.expiresAt());
	}
}
