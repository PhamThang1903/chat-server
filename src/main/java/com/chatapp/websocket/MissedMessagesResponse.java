package com.chatapp.websocket;

import com.chatapp.message.MessageResponse;
import java.util.List;
import java.util.UUID;

public record MissedMessagesResponse(
		UUID conversationId,
		long afterSeq,
		List<MessageResponse> messages) {
}
