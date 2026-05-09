package com.chatapp.upload;

import com.chatapp.auth.CurrentUser;
import com.chatapp.message.MessageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/uploads")
@RequiredArgsConstructor
public class UploadController {

	private final UploadService uploadService;

	@PostMapping("/presign")
	public PresignUploadResponse presign(@Valid @RequestBody PresignUploadRequest request) {
		return uploadService.presign(CurrentUser.principal().userId(), request);
	}

	@PostMapping("/confirm")
	@ResponseStatus(HttpStatus.CREATED)
	public MessageResponse confirm(@Valid @RequestBody ConfirmUploadRequest request) {
		return uploadService.confirm(CurrentUser.principal().userId(), request);
	}
}
