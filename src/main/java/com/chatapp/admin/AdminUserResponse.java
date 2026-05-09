package com.chatapp.admin;

import com.chatapp.user.ChatUser;
import java.time.Instant;
import java.util.UUID;

public record AdminUserResponse(
		UUID id,
		String username,
		String email,
		String displayName,
		String role,
		Instant lastSeenAt,
		Instant createdAt,
		AdminUserStatus status) {

	static AdminUserResponse from(ChatUser user) {
		return new AdminUserResponse(
				user.getId(),
				user.getUsername(),
				user.getEmail(),
				user.getDisplayName(),
				"ROLE_" + user.getRole().name(),
				user.getLastSeenAt(),
				user.getCreatedAt(),
				user.getDeletedAt() == null ? AdminUserStatus.ACTIVE : AdminUserStatus.DELETED);
	}
}
