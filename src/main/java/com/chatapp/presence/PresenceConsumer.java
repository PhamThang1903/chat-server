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
public class PresenceConsumer {

	private final ObjectMapper objectMapper;
	private final ConversationMemberRepository memberRepository;
	private final WebSocketSessionRegistry sessionRegistry;

	@KafkaListener(topics = KafkaTopics.CHAT_PRESENCE, groupId = "chat-server-presence")
	public void consume(String payload) throws Exception {
		PresenceEvent event = objectMapper.readValue(payload, PresenceEvent.class);
		List<UUID> contacts = memberRepository.findContactUserIds(event.userId());
		for (UUID contactId : contacts) {
			for (DeviceSession session : sessionRegistry.activeSessions(contactId)) {
				sessionRegistry.sendToSession(contactId, session.socketId(), "/queue/presence", event);
			}
		}
	}
}
