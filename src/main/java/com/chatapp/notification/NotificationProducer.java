package com.chatapp.notification;

import com.chatapp.kafka.KafkaTopics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationProducer {

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper objectMapper;

	public void publish(NotificationEvent event) {
		kafkaTemplate.send(KafkaTopics.CHAT_NOTIFICATIONS, event.userId().toString(), toJson(event));
	}

	private String toJson(NotificationEvent event) {
		try {
			return objectMapper.writeValueAsString(event);
		}
		catch (JsonProcessingException ex) {
			throw new IllegalStateException("Unable to serialize notification event", ex);
		}
	}
}
