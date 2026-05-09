package com.chatapp.conversation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record CreateGroupConversationRequest(
		@NotBlank @Size(max = 200) String name,
		@Size(max = 2048) String avatarUrl,
		@NotEmpty @Size(max = 199) List<UUID> memberIds) {
}
