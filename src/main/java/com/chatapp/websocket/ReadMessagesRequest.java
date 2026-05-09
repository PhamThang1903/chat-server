package com.chatapp.websocket;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ReadMessagesRequest(
		@NotNull UUID conversationId,
		@Min(1) long upToSeqNumber) {
}
