package com.chatapp.notification;

import com.chatapp.auth.DeviceType;
import com.chatapp.kafka.DeliveryEvent;
import com.chatapp.kafka.DeliveryProducer;
import com.chatapp.kafka.KafkaTopics;
import com.chatapp.message.MessageStatus;
import com.chatapp.user.ChatUser;
import com.chatapp.user.UserRepository;
import com.chatapp.websocket.WebSocketSessionRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationConsumer {

	private final ObjectMapper objectMapper;
	private final UserRepository userRepository;
	private final WebSocketSessionRegistry sessionRegistry;
	private final FcmGateway fcmGateway;
	private final DeliveryProducer deliveryProducer;

	@KafkaListener(topics = KafkaTopics.CHAT_NOTIFICATIONS, groupId = "chat-server-notifications")
	@Transactional
	public void consume(String payload) throws Exception {
		NotificationEvent event = objectMapper.readValue(payload, NotificationEvent.class);
		Optional<ChatUser> maybeUser = userRepository.findByIdAndDeletedAtIsNull(event.userId());
		if (maybeUser.isEmpty()) {
			log.debug("Skipping notification for missing user {}", event.userId());
			return;
		}

		ChatUser user = maybeUser.get();
		sendIfDeviceOffline(user, new FcmDevice(DeviceType.MOBILE, user.getFcmTokenMobile()), event);
		sendIfDeviceOffline(user, new FcmDevice(DeviceType.WEB, user.getFcmTokenWeb()), event);
	}

	private void sendIfDeviceOffline(ChatUser user, FcmDevice device, NotificationEvent event) {
		if (device.token() == null || device.token().isBlank()) {
			return;
		}
		if (sessionRegistry.hasActiveSession(user.getId(), device.deviceType())) {
			return;
		}
		FcmSendResult result = fcmGateway.send(device, event);
		if (result.success()) {
			deliveryProducer.publish(new DeliveryEvent(
					event.messageId(),
					event.conversationId(),
					MessageStatus.DELIVERED,
					user.getId(),
					Instant.now()));
		}
		if (result.unregistered()) {
			clearToken(user, device.deviceType());
		}
	}

	private void clearToken(ChatUser user, DeviceType deviceType) {
		if (deviceType == DeviceType.MOBILE) {
			user.setFcmTokenMobile(null);
		}
		else {
			user.setFcmTokenWeb(null);
		}
	}
}
