package com.chatapp.upload;

import com.chatapp.message.MessageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ConfirmUploadRequest(
		@NotBlank @Size(max = 512) String uploadKey,
		@NotNull UUID conversationId,
		@NotNull MessageType type,
		@Size(max = 128) String clientTempId) {
}
