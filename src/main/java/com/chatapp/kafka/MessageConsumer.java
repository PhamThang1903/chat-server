package com.chatapp.kafka;

import com.chatapp.conversation.ConversationMemberRepository;
import com.chatapp.message.MessageStatus;
import com.chatapp.metrics.ChatMetrics;
import com.chatapp.notification.NotificationEvent;
import com.chatapp.notification.NotificationProducer;
import com.chatapp.user.ChatUser;
import com.chatapp.user.UserRepository;
import com.chatapp.websocket.DeviceSession;
import com.chatapp.websocket.WebSocketSessionRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class MessageConsumer {

	private final ObjectMapper objectMapper;
	private final ConversationMemberRepository memberRepository;
	private final WebSocketSessionRegistry sessionRegistry;
	private final DeliveryProducer deliveryProducer;
	private final NotificationProducer notificationProducer;
	private final UserRepository userRepository;
	private final ChatMetrics chatMetrics;

	@KafkaListener(topics = KafkaTopics.CHAT_MESSAGES, groupId = "chat-server-fanout")
	public void consume(String payload) throws Exception {
		MessageEvent event = objectMapper.readValue(payload, MessageEvent.class);
		List<UUID> recipientIds = memberRepository.findUserIdsByConversationId(event.conversationId()).stream()
				.filter(userId -> !userId.equals(event.senderId()))
				.toList();
		ChatUser sender = userRepository.findByIdAndDeletedAtIsNull(event.senderId()).orElse(null);
		String senderName = sender == null ? "New message" : displayName(sender);
		long onlineSessions = 0;
		for (UUID recipientId : recipientIds) {
			List<DeviceSession> sessions = sessionRegistry.activeSessions(recipientId);
			for (DeviceSession session : sessions) {
				sessionRegistry.sendToSession(recipientId, session.socketId(), "/queue/messages", event);
				onlineSessions++;
			}
			if (!sessions.isEmpty()) {
				deliveryProducer.publish(new DeliveryEvent(
						event.id(),
						event.conversationId(),
						MessageStatus.DELIVERED,
						recipientId,
						Instant.now()));
			}
			notificationProducer.publish(new NotificationEvent(
					recipientId,
					event.conversationId(),
					event.id(),
					event.senderId(),
					senderName,
					preview(event),
					"NEW_MESSAGE"));
		}
		chatMetrics.messageFanout(recipientIds.size(), onlineSessions, event.createdAt());
		log.debug("Consumed message {} for conversation {}. Recipients={}, onlineSessions={}",
				event.id(), event.conversationId(), recipientIds.size(), onlineSessions);
	}

	private String displayName(ChatUser user) {
		return user.getDisplayName() == null || user.getDisplayName().isBlank()
				? user.getUsername()
				: user.getDisplayName();
	}

	private String preview(MessageEvent event) {
		if (event.content() != null && !event.content().isBlank()) {
			return event.content().length() <= 120 ? event.content() : event.content().substring(0, 117) + "...";
		}
		return switch (event.type()) {
			case IMAGE -> "Sent an image";
			case FILE -> "Sent a file";
			case TEXT -> "New message";
		};
	}
}
