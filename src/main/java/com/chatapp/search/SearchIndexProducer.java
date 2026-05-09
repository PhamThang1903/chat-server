package com.chatapp.search;

import com.chatapp.kafka.KafkaTopics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SearchIndexProducer {

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper objectMapper;

	public void publishDelete(UUID messageId) {
		kafkaTemplate.send(KafkaTopics.CHAT_SEARCH_INDEX, messageId.toString(), toJson(SearchIndexEvent.delete(messageId)));
	}

	private String toJson(SearchIndexEvent event) {
		try {
			return objectMapper.writeValueAsString(event);
		}
		catch (JsonProcessingException ex) {
			throw new IllegalStateException("Unable to serialize search index event", ex);
		}
	}
}
