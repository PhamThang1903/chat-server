package com.chatapp.conversation;

import java.time.Instant;
import java.util.UUID;

public record ConversationMemberResponse(
		UUID userId,
		String username,
		String displayName,
		String avatarUrl,
		MemberRole role,
		Instant joinedAt,
		long lastReadSeq) {

	public static ConversationMemberResponse from(ConversationMember member) {
		return new ConversationMemberResponse(
				member.getUser().getId(),
				member.getUser().getUsername(),
				member.getUser().getDisplayName(),
				member.getUser().getAvatarUrl(),
				member.getRole(),
				member.getJoinedAt(),
				member.getLastReadSeq());
	}
}
