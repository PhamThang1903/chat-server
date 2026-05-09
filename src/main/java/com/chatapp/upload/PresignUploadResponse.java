package com.chatapp.upload;

import java.time.Instant;

public record PresignUploadResponse(
		String uploadKey,
		String uploadUrl,
		String method,
		Instant expiresAt) {
}
