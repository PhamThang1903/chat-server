package com.chatapp.upload;

import java.util.UUID;

public record PendingUpload(
		String uploadKey,
		String filename,
		long size,
		String mimeType,
		UUID conversationId,
		UUID ownerId) {
}
