package com.chatapp.kafka;

import com.chatapp.message.MessageType;
import com.chatapp.metrics.ChatMetrics;
import com.chatapp.search.SearchIndexEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MessageProducer {

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper objectMapper;
	private final ChatMetrics chatMetrics;

	public void publish(MessageEvent event) {
		kafkaTemplate.send(KafkaTopics.CHAT_MESSAGES, event.conversationId().toString(), toJson(event));
		chatMetrics.messagePublished(event.type().name());
		if (event.type() == MessageType.TEXT && event.content() != null && !event.content().isBlank()) {
			kafkaTemplate.send(KafkaTopics.CHAT_SEARCH_INDEX, event.id().toString(), toJson(SearchIndexEvent.index(event)));
		}
	}

	private String toJson(Object event) {
		try {
			return objectMapper.writeValueAsString(event);
		}
		catch (JsonProcessingException ex) {
			throw new IllegalStateException("Unable to serialize Kafka event", ex);
		}
	}
}
