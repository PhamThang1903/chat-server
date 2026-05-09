package com.chatapp.kafka;

import com.chatapp.message.MessageStatus;
import java.time.Instant;
import java.util.UUID;

public record DeliveryEvent(
		UUID messageId,
		UUID conversationId,
		MessageStatus status,
		UUID updatedBy,
		Instant updatedAt,
		Long recipientCount,
		Long deliveredCount,
		Long readCount) {

	public DeliveryEvent(
			UUID messageId,
			UUID conversationId,
			MessageStatus status,
			UUID updatedBy,
			Instant updatedAt) {
		this(messageId, conversationId, status, updatedBy, updatedAt, null, null, null);
	}
}
