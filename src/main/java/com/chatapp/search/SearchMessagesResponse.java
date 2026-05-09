package com.chatapp.search;

import java.util.List;

public record SearchMessagesResponse(
		long total,
		int page,
		int size,
		List<SearchMessageResult> results) {
}
