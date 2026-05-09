package com.chatapp.kafka;

import com.chatapp.delivery.MessageDelivery;
import com.chatapp.delivery.MessageDeliveryRepository;
import com.chatapp.delivery.DeliveryStatusService;
import com.chatapp.delivery.DeliveryStatusSummary;
import com.chatapp.message.Message;
import com.chatapp.message.MessageRepository;
import com.chatapp.websocket.DeviceSession;
import com.chatapp.websocket.WebSocketSessionRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeliveryConsumer {

	private final ObjectMapper objectMapper;
	private final MessageDeliveryRepository deliveryRepository;
	private final MessageRepository messageRepository;
	private final WebSocketSessionRegistry sessionRegistry;
	private final DeliveryStatusService deliveryStatusService;

	@KafkaListener(topics = KafkaTopics.CHAT_DELIVERY_STATUS, groupId = "chat-server-delivery")
	@Transactional
	public void consume(String payload) throws Exception {
		DeliveryEvent event = objectMapper.readValue(payload, DeliveryEvent.class);
		MessageDelivery delivery = deliveryRepository.findByMessage_IdAndUser_Id(event.messageId(), event.updatedBy())
				.orElseThrow(() -> new IllegalStateException("Message delivery row not found"));
		if (event.status().ordinal() > delivery.getStatus().ordinal()) {
			delivery.setStatus(event.status());
			delivery.setUpdatedAt(event.updatedAt() == null ? Instant.now() : event.updatedAt());
		}

		messageRepository.findByIdAndDeletedAtIsNull(event.messageId()).ifPresent(message -> {
			DeliveryStatusSummary summary = deliveryStatusService.refreshAggregate(message);
			sendStatusToSender(message, enrich(event, summary));
		});
		log.debug("Updated delivery status for message {} and user {} to {}",
				event.messageId(), event.updatedBy(), event.status());
	}

	private void sendStatusToSender(Message message, DeliveryEvent event) {
		List<DeviceSession> sessions = sessionRegistry.activeSessions(message.getSender().getId());
		for (DeviceSession session : sessions) {
			sessionRegistry.sendToSession(message.getSender().getId(), session.socketId(), "/queue/delivery-status", event);
		}
	}

	private DeliveryEvent enrich(DeliveryEvent event, DeliveryStatusSummary summary) {
		return new DeliveryEvent(
				event.messageId(),
				event.conversationId(),
				summary.status(),
				event.updatedBy(),
				event.updatedAt(),
				summary.recipientCount(),
				summary.deliveredCount(),
				summary.readCount());
	}
}
