package com.chatapp.notification;

import java.util.UUID;

public record NotificationEvent(
		UUID userId,
		UUID conversationId,
		UUID messageId,
		UUID senderId,
		String senderDisplayName,
		String messagePreview,
		String type) {
}
