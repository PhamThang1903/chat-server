package com.chatapp.upload;

import com.chatapp.common.BadRequestException;
import com.chatapp.common.ForbiddenException;
import com.chatapp.conversation.ConversationMemberRepository;
import com.chatapp.message.MessageResponse;
import com.chatapp.message.MessageService;
import com.chatapp.message.MessageType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.http.Method;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(UploadProperties.class)
public class UploadService {

	private static final Duration PRESIGN_TTL = Duration.ofMinutes(15);
	private static final Duration DOWNLOAD_TTL = Duration.ofHours(24);
	private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
			"image/jpeg",
			"image/png",
			"image/gif",
			"image/webp",
			"application/pdf",
			"application/zip",
			"text/plain",
			"application/msword",
			"application/vnd.openxmlformats-officedocument.wordprocessingml.document",
			"application/vnd.ms-excel",
			"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
			"application/vnd.ms-powerpoint",
			"application/vnd.openxmlformats-officedocument.presentationml.presentation");

	private final MinioClient minioClient;
	private final MinioProperties minioProperties;
	private final UploadProperties uploadProperties;
	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;
	private final MessageService messageService;
	private final ConversationMemberRepository memberRepository;

	public PresignUploadResponse presign(UUID currentUserId, PresignUploadRequest request) {
		validateUpload(request.filename(), request.size(), request.mimeType());
		if (!memberRepository.existsByConversation_IdAndUser_Id(request.conversationId(), currentUserId)) {
			throw new ForbiddenException("You are not a member of this conversation");
		}
		String uploadKey = "uploads/%s/%s/%s".formatted(
				currentUserId,
				UUID.randomUUID(),
				sanitizeFilename(request.filename()));
		try {
			String uploadUrl = minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
					.method(Method.PUT)
					.bucket(minioProperties.bucket())
					.object(uploadKey)
					.expiry((int) PRESIGN_TTL.toSeconds())
					.extraHeaders(Map.of("Content-Type", request.mimeType()))
					.build());
			PendingUpload pendingUpload = new PendingUpload(
					uploadKey,
					request.filename(),
					request.size(),
					request.mimeType(),
					request.conversationId(),
					currentUserId);
			redisTemplate.opsForValue().set(pendingKey(uploadKey), toJson(pendingUpload), PRESIGN_TTL);
			return new PresignUploadResponse(uploadKey, uploadUrl, "PUT", Instant.now().plus(PRESIGN_TTL));
		}
		catch (Exception ex) {
			throw new IllegalStateException("Unable to create presigned upload URL", ex);
		}
	}

	public MessageResponse confirm(UUID currentUserId, ConfirmUploadRequest request) {
		PendingUpload pendingUpload = loadPendingUpload(request.uploadKey());
		if (!pendingUpload.ownerId().equals(currentUserId)) {
			throw new ForbiddenException("Upload does not belong to current user");
		}
		if (!pendingUpload.conversationId().equals(request.conversationId())) {
			throw new BadRequestException("Upload conversation does not match confirm request");
		}
		validateMessageType(request.type(), pendingUpload.mimeType());
		StatObjectResponse stat = statObject(request.uploadKey());
		if (stat.size() != pendingUpload.size()) {
			throw new BadRequestException("Uploaded object size does not match presign request");
		}
		if (!pendingUpload.mimeType().equals(stat.contentType())) {
			throw new BadRequestException("Uploaded object MIME type does not match presign request");
		}

		String downloadUrl = presignDownloadUrl(request.uploadKey());
		Map<String, Object> metadata = Map.of(
				"filename", pendingUpload.filename(),
				"size", pendingUpload.size(),
				"mime_type", pendingUpload.mimeType(),
				"url", downloadUrl,
				"upload_key", request.uploadKey());
		MessageResponse response = messageService.sendAttachment(
				currentUserId,
				request.conversationId(),
				request.type(),
				metadata,
				request.clientTempId());
		redisTemplate.delete(pendingKey(request.uploadKey()));
		return response;
	}

	private void validateUpload(String filename, long size, String mimeType) {
		if (size > uploadProperties.maxFileSizeBytes()) {
			throw new BadRequestException("File size exceeds maximum allowed size");
		}
		if (!ALLOWED_MIME_TYPES.contains(mimeType)) {
			throw new BadRequestException("MIME type is not allowed");
		}
		if (sanitizeFilename(filename).isBlank()) {
			throw new BadRequestException("Filename is invalid");
		}
	}

	private void validateMessageType(MessageType type, String mimeType) {
		if (type == MessageType.IMAGE && !mimeType.startsWith("image/")) {
			throw new BadRequestException("IMAGE message requires an image MIME type");
		}
		if (type == MessageType.FILE && mimeType.startsWith("image/")) {
			throw new BadRequestException("Image MIME types must be confirmed as IMAGE messages");
		}
		if (type == MessageType.TEXT) {
			throw new BadRequestException("Upload confirm supports IMAGE or FILE messages only");
		}
	}

	private PendingUpload loadPendingUpload(String uploadKey) {
		String json = redisTemplate.opsForValue().get(pendingKey(uploadKey));
		if (json == null) {
			throw new BadRequestException("Upload key is expired or unknown");
		}
		try {
			return objectMapper.readValue(json, PendingUpload.class);
		}
		catch (JsonProcessingException ex) {
			throw new IllegalStateException("Unable to parse pending upload metadata", ex);
		}
	}

	private StatObjectResponse statObject(String uploadKey) {
		try {
			return minioClient.statObject(StatObjectArgs.builder()
					.bucket(minioProperties.bucket())
					.object(uploadKey)
					.build());
		}
		catch (Exception ex) {
			throw new BadRequestException("Uploaded object was not found");
		}
	}

	private String presignDownloadUrl(String uploadKey) {
		try {
			return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
					.method(Method.GET)
					.bucket(minioProperties.bucket())
					.object(uploadKey)
					.expiry((int) DOWNLOAD_TTL.toSeconds())
					.build());
		}
		catch (Exception ex) {
			throw new IllegalStateException("Unable to create presigned download URL", ex);
		}
	}

	private String toJson(PendingUpload pendingUpload) {
		try {
			return objectMapper.writeValueAsString(pendingUpload);
		}
		catch (JsonProcessingException ex) {
			throw new IllegalStateException("Unable to serialize pending upload metadata", ex);
		}
	}

	private String pendingKey(String uploadKey) {
		return "upload:pending:" + uploadKey;
	}

	private String sanitizeFilename(String filename) {
		return filename.replace("\\", "_")
				.replace("/", "_")
				.replaceAll("[\\r\\n\\t]", "_")
				.trim();
	}
}
