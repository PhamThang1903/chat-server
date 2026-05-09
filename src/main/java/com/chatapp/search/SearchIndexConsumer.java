package com.chatapp.search;

import com.chatapp.kafka.KafkaTopics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SearchIndexConsumer {

	private final ObjectMapper objectMapper;
	private final SearchIndexService searchIndexService;

	@KafkaListener(topics = KafkaTopics.CHAT_SEARCH_INDEX, groupId = "chat-search-indexer")
	public void consume(String payload) throws JsonProcessingException {
		SearchIndexEvent event = objectMapper.readValue(payload, SearchIndexEvent.class);
		if (event.action() == SearchIndexAction.DELETE) {
			searchIndexService.delete(event.messageId());
			return;
		}
		searchIndexService.index(event);
	}
}
