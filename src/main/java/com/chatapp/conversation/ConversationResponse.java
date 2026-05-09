package com.chatapp.conversation;

import java.time.Instant;
import java.util.UUID;

public record ConversationResponse(
		UUID id,
		ConversationType type,
		String name,
		String avatarUrl,
		UUID createdBy,
		Instant createdAt,
		Instant lastMessageAt,
		long memberCount,
		MemberRole currentUserRole,
		String lastMessagePreview) {
}
