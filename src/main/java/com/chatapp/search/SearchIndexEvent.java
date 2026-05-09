package com.chatapp.search;

import com.chatapp.kafka.MessageEvent;
import java.time.Instant;
import java.util.UUID;

public record SearchIndexEvent(
		SearchIndexAction action,
		UUID messageId,
		UUID conversationId,
		UUID senderId,
		String content,
		Instant createdAt,
		Instant expiresAt) {

	public static SearchIndexEvent index(MessageEvent event) {
		return new SearchIndexEvent(
				SearchIndexAction.INDEX,
				event.id(),
				event.conversationId(),
				event.senderId(),
				event.content(),
				event.createdAt(),
				event.expiresAt());
	}

	public static SearchIndexEvent delete(UUID messageId) {
		return new SearchIndexEvent(SearchIndexAction.DELETE, messageId, null, null, null, null, null);
	}
}
