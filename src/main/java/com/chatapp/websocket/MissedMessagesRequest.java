package com.chatapp.websocket;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record MissedMessagesRequest(
		@NotEmpty List<ConversationCursor> conversations,
		@Min(1) int sizePerConversation) {

	public record ConversationCursor(
			@NotNull UUID conversationId,
			@Min(0) long lastReceivedSeq) {
	}
}
