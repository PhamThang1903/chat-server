package com.chatapp.websocket;

import com.chatapp.auth.ChatPrincipal;
import com.chatapp.common.ForbiddenException;
import com.chatapp.conversation.ConversationMemberRepository;
import com.chatapp.presence.PresenceEvent;
import com.chatapp.presence.PresenceProducer;
import com.chatapp.presence.PresenceStatus;
import com.chatapp.presence.TypingEvent;
import com.chatapp.presence.TypingProducer;
import com.chatapp.user.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PresenceService {

	private static final Duration PRESENCE_TTL = Duration.ofSeconds(60);
	private static final Duration TYPING_TTL = Duration.ofSeconds(5);

	private final StringRedisTemplate redisTemplate;
	private final WebSocketSessionRegistry sessionRegistry;
	private final PresenceProducer presenceProducer;
	private final TypingProducer typingProducer;
	private final ConversationMemberRepository memberRepository;
	private final UserRepository userRepository;
	private final TaskScheduler taskScheduler;

	public void heartbeat(ChatPrincipal principal) {
		redisTemplate.opsForValue().set("presence:" + principal.userId(), "ONLINE", PRESENCE_TTL);
		sessionRegistry.refresh(principal);
	}

	public void connected(ChatPrincipal principal) {
		boolean wasOffline = !isOnline(principal.userId());
		heartbeat(principal);
		if (wasOffline) {
			presenceProducer.publish(new PresenceEvent(principal.userId(), PresenceStatus.ONLINE, Instant.now()));
		}
	}

	@Transactional
	public void disconnected(ChatPrincipal principal) {
		if (!sessionRegistry.activeSessions(principal.userId()).isEmpty()) {
			return;
		}
		redisTemplate.delete("presence:" + principal.userId());
		userRepository.findByIdAndDeletedAtIsNull(principal.userId()).ifPresent(user -> user.setLastSeenAt(Instant.now()));
		presenceProducer.publish(new PresenceEvent(principal.userId(), PresenceStatus.OFFLINE, Instant.now()));
	}

	public void typing(ChatPrincipal principal, UUID conversationId, boolean typing) {
		if (!memberRepository.existsByConversation_IdAndUser_Id(conversationId, principal.userId())) {
			throw new ForbiddenException("You are not a member of this conversation");
		}
		String key = "typing:" + conversationId + ":" + principal.userId();
		if (typing) {
			String token = UUID.randomUUID().toString();
			redisTemplate.opsForValue().set(key, token, TYPING_TTL);
			scheduleTypingExpiry(principal.userId(), conversationId, key, token);
		}
		else {
			redisTemplate.delete(key);
		}
		typingProducer.publish(new TypingEvent(conversationId, principal.userId(), typing, Instant.now()));
	}

	public boolean isOnline(UUID userId) {
		return Boolean.TRUE.equals(redisTemplate.hasKey("presence:" + userId));
	}

	private void scheduleTypingExpiry(UUID userId, UUID conversationId, String key, String token) {
		taskScheduler.schedule(() -> {
			String currentToken = redisTemplate.opsForValue().get(key);
			if (token.equals(currentToken)) {
				redisTemplate.delete(key);
				typingProducer.publish(new TypingEvent(conversationId, userId, false, Instant.now()));
			}
		}, Instant.now().plus(TYPING_TTL));
	}
}
