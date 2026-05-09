package com.chatapp.search;

import com.chatapp.auth.CurrentUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

	private final MessageSearchService messageSearchService;

	@GetMapping("/messages")
	public SearchMessagesResponse messages(
			@RequestParam String q,
			@RequestParam(required = false) UUID conversationId,
			@RequestParam(name = "from", required = false) UUID from,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return messageSearchService.search(CurrentUser.principal().userId(), q, conversationId, from, page, size);
	}
}
