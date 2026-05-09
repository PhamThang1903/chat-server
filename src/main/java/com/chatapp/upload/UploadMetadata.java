package com.chatapp.upload;

public record UploadMetadata(
		String filename,
		long size,
		String mimeType,
		String url,
		String uploadKey) {
}
