package com.chatapp.message;

import com.chatapp.delivery.DeliveryStatusSummary;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record MessageResponse(
		UUID id,
		String clientTempId,
		UUID conversationId,
		UUID senderId,
		MessageType type,
		String content,
		Map<String, Object> metadata,
		long sequenceNumber,
		MessageStatus status,
		DeliveryStatusSummary delivery,
		UUID replyToId,
		Instant createdAt,
		Instant expiresAt) {

	public static MessageResponse from(Message message, String clientTempId) {
		return from(message, clientTempId, null);
	}

	public static MessageResponse from(Message message, String clientTempId, DeliveryStatusSummary delivery) {
		UUID replyToId = message.getReplyTo() == null ? null : message.getReplyTo().getId();
		return new MessageResponse(
				message.getId(),
				clientTempId,
				message.getConversation().getId(),
				message.getSender().getId(),
				message.getType(),
				message.getContent(),
				message.getMetadata(),
				message.getSequenceNumber(),
				delivery == null ? message.getStatus() : delivery.status(),
				delivery,
				replyToId,
				message.getCreatedAt(),
				message.getExpiresAt());
	}
}
