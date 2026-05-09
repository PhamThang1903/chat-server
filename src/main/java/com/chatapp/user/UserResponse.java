package com.chatapp.user;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
		UUID id,
		String username,
		String email,
		String displayName,
		String avatarUrl,
		boolean isOnline,
		Instant lastSeenAt,
		Instant createdAt) {

	public static UserResponse from(ChatUser user) {
		return from(user, false);
	}

	public static UserResponse from(ChatUser user, boolean isOnline) {
		return new UserResponse(
				user.getId(),
				user.getUsername(),
				user.getEmail(),
				user.getDisplayName(),
				user.getAvatarUrl(),
				isOnline,
				user.getLastSeenAt(),
				user.getCreatedAt());
	}
}
