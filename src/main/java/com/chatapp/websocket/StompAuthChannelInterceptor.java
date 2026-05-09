package com.chatapp.websocket;

import com.chatapp.auth.ChatPrincipal;
import com.chatapp.auth.JwtService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

	private static final String BEARER_PREFIX = "Bearer ";

	private final JwtService jwtService;
	private final WebSocketSessionRegistry sessionRegistry;
	private final PresenceService presenceService;

	@Override
	public Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = StompHeaderAccessor.wrap(message);
		if (StompCommand.CONNECT.equals(accessor.getCommand())) {
			ChatPrincipal principal = jwtService.parseAccessToken(resolveToken(accessor));
			accessor.setUser(principal);
			sessionRegistry.register(principal, accessor.getSessionId());
			presenceService.connected(principal);
		}
		else if (StompCommand.DISCONNECT.equals(accessor.getCommand()) && accessor.getUser() instanceof ChatPrincipal principal) {
			sessionRegistry.unregister(principal, accessor.getSessionId());
			presenceService.disconnected(principal);
		}
		return message;
	}

	private String resolveToken(StompHeaderAccessor accessor) {
		String authorization = accessor.getFirstNativeHeader("Authorization");
		if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
			return authorization.substring(BEARER_PREFIX.length());
		}
		String tokenHeader = accessor.getFirstNativeHeader("token");
		if (tokenHeader != null && !tokenHeader.isBlank()) {
			return tokenHeader;
		}
		Map<String, Object> attributes = accessor.getSessionAttributes();
		Object tokenAttribute = attributes == null ? null : attributes.get(JwtHandshakeInterceptor.TOKEN_ATTRIBUTE);
		if (tokenAttribute instanceof String token && !token.isBlank()) {
			return token;
		}
		List<String> tokens = accessor.getNativeHeader("access_token");
		if (tokens != null && !tokens.isEmpty()) {
			return tokens.getFirst();
		}
		throw new IllegalArgumentException("Missing WebSocket access token");
	}
}
