package com.chatapp.message;

import com.chatapp.auth.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}/messages")
@RequiredArgsConstructor
public class MessageController {

	private final MessageService messageService;

	@GetMapping
	public MessagePageResponse list(
			@PathVariable UUID conversationId,
			@RequestParam(required = false) Long beforeSeq,
			@RequestParam(defaultValue = "50") int size) {
		return messageService.list(CurrentUser.principal().userId(), conversationId, beforeSeq, size);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public MessageResponse send(
			@PathVariable UUID conversationId,
			@Valid @RequestBody SendMessageRequest request) {
		return messageService.sendText(CurrentUser.principal().userId(), conversationId, request);
	}

	@GetMapping("/missed")
	public List<MessageResponse> missed(
			@PathVariable UUID conversationId,
			@RequestParam(name = "after_seq", defaultValue = "0") long afterSeq,
			@RequestParam(defaultValue = "500") int size) {
		return messageService.missed(CurrentUser.principal().userId(), conversationId, afterSeq, size);
	}
}
