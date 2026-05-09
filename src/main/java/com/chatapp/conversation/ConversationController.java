package com.chatapp.conversation;

import com.chatapp.auth.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations")
@RequiredArgsConstructor
public class ConversationController {

	private final ConversationService conversationService;

	@GetMapping
	public Page<ConversationResponse> list(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		Pageable pageable = PageRequest.of(
				Math.max(page, 0),
				Math.min(Math.max(size, 1), 50),
				Sort.by(Sort.Direction.DESC, "lastMessageAt"));
		return conversationService.list(CurrentUser.principal().userId(), pageable);
	}

	@PostMapping("/direct")
	@ResponseStatus(HttpStatus.CREATED)
	public ConversationResponse createDirect(@Valid @RequestBody CreateDirectConversationRequest request) {
		return conversationService.createOrGetDirect(CurrentUser.principal().userId(), request);
	}

	@PostMapping("/group")
	@ResponseStatus(HttpStatus.CREATED)
	public ConversationResponse createGroup(@Valid @RequestBody CreateGroupConversationRequest request) {
		return conversationService.createGroup(CurrentUser.principal().userId(), request);
	}

	@GetMapping("/{id}")
	public ConversationResponse getDetail(@PathVariable UUID id) {
		return conversationService.getDetail(CurrentUser.principal().userId(), id);
	}

	@PutMapping("/{id}")
	public ConversationResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateConversationRequest request) {
		return conversationService.updateGroup(CurrentUser.principal().userId(), id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void leave(@PathVariable UUID id) {
		conversationService.leave(CurrentUser.principal().userId(), id);
	}

	@GetMapping("/{id}/members")
	public List<ConversationMemberResponse> listMembers(@PathVariable UUID id) {
		return conversationService.listMembers(CurrentUser.principal().userId(), id);
	}

	@PostMapping("/{id}/members")
	public List<ConversationMemberResponse> addMembers(
			@PathVariable UUID id,
			@Valid @RequestBody AddMembersRequest request) {
		return conversationService.addMembers(CurrentUser.principal().userId(), id, request);
	}

	@DeleteMapping("/{id}/members/{uid}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void removeMember(@PathVariable UUID id, @PathVariable UUID uid) {
		conversationService.removeMember(CurrentUser.principal().userId(), id, uid);
	}

	@PutMapping("/{id}/members/{uid}/role")
	public ConversationMemberResponse changeRole(
			@PathVariable UUID id,
			@PathVariable UUID uid,
			@Valid @RequestBody ChangeMemberRoleRequest request) {
		return conversationService.changeRole(CurrentUser.principal().userId(), id, uid, request);
	}
}
