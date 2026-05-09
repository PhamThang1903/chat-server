package com.chatapp.conversation;

import jakarta.validation.constraints.Size;

public record UpdateConversationRequest(
		@Size(max = 200) String name,
		@Size(max = 2048) String avatarUrl) {
}
