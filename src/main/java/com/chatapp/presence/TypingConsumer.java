package com.chatapp.presence;

import com.chatapp.conversation.ConversationMemberRepository;
import com.chatapp.kafka.KafkaTopics;
import com.chatapp.websocket.DeviceSession;
import com.chatapp.websocket.WebSocketSessionRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TypingConsumer {

	private final ObjectMapper objectMapper;
	private final ConversationMemberRepository memberRepository;
	private final WebSocketSessionRegistry sessionRegistry;

	@KafkaListener(topics = KafkaTopics.CHAT_TYPING, groupId = "chat-server-typing")
	public void consume(String payload) throws Exception {
		TypingEvent event = objectMapper.readValue(payload, TypingEvent.class);
		List<UUID> recipients = memberRepository.findUserIdsByConversationId(event.conversationId()).stream()
				.filter(userId -> !userId.equals(event.userId()))
				.toList();
		for (UUID recipientId : recipients) {
			for (DeviceSession session : sessionRegistry.activeSessions(recipientId)) {
				sessionRegistry.sendToSession(recipientId, session.socketId(), "/queue/presence", event);
			}
		}
	}
}
