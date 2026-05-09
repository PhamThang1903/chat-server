package com.chatapp.search;

import java.time.Instant;
import java.util.UUID;

public record SearchMessageResult(
		UUID messageId,
		UUID conversationId,
		String conversationName,
		UUID senderId,
		String senderName,
		String snippet,
		Instant createdAt) {
}
