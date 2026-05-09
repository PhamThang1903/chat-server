package com.chatapp.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeliveryProducer {

	private final KafkaTemplate<String, String> kafkaTemplate;
	private final ObjectMapper objectMapper;

	public void publish(DeliveryEvent event) {
		kafkaTemplate.send(KafkaTopics.CHAT_DELIVERY_STATUS, event.messageId().toString(), toJson(event));
	}

	private String toJson(DeliveryEvent event) {
		try {
			return objectMapper.writeValueAsString(event);
		}
		catch (JsonProcessingException ex) {
			throw new IllegalStateException("Unable to serialize delivery event", ex);
		}
	}
}
