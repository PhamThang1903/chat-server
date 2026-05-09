package com.chatapp.message;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record SendMessageRequest(
		@NotNull MessageType type,
		@NotBlank @Size(max = 10000) String content,
		UUID replyToId,
		@Size(max = 128) String clientTempId) {
}
