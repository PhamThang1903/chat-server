package com.chatapp.upload;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record PresignUploadRequest(
		@NotBlank @Size(max = 255) String filename,
		@Min(1) long size,
		@NotBlank @Size(max = 255) String mimeType,
		@NotNull UUID conversationId) {
}
