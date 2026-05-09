package com.chatapp.search;

import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MessageSearchDocument {

	private UUID messageId;
	private UUID conversationId;
	private UUID senderId;
	private String content;
	private Instant createdAt;
	private Instant expiresAt;

	public MessageSearchDocument(SearchIndexEvent event) {
		this.messageId = event.messageId();
		this.conversationId = event.conversationId();
		this.senderId = event.senderId();
		this.content = event.content();
		this.createdAt = event.createdAt();
		this.expiresAt = event.expiresAt();
	}
}
