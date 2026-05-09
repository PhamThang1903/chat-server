package com.chatapp.websocket;

import com.chatapp.auth.ChatPrincipal;
import com.chatapp.kafka.DeliveryEvent;
import com.chatapp.message.MessageResponse;
import com.chatapp.message.MessageService;
import com.chatapp.message.SendMessageRequest;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

	private final MessageService messageService;
	private final WebSocketRateLimiter rateLimiter;
	private final PresenceService presenceService;

	@MessageMapping("/message.send")
	@SendToUser("/queue/messages")
	public MessageResponse sendMessage(ChatPrincipal principal, @Valid @Payload WebSocketSendMessageRequest request) {
		rateLimiter.checkMessageSend(principal.userId());
		SendMessageRequest sendRequest = new SendMessageRequest(
				request.type(),
				request.content(),
				request.replyToId(),
				request.clientTempId());
		return messageService.sendText(principal.userId(), request.conversationId(), sendRequest);
	}

	@MessageMapping("/message.read")
	@SendToUser("/queue/delivery-status")
	public DeliveryEvent markRead(ChatPrincipal principal, @Valid @Payload ReadMessagesRequest request) {
		return messageService.markRead(principal.userId(), request.conversationId(), request.upToSeqNumber());
	}

	@MessageMapping("/presence.heartbeat")
	public void heartbeat(ChatPrincipal principal) {
		presenceService.heartbeat(principal);
	}

	@MessageMapping("/typing.start")
	public void typingStart(ChatPrincipal principal, @Valid @Payload TypingRequest request) {
		presenceService.typing(principal, request.conversationId(), true);
	}

	@MessageMapping("/typing.stop")
	public void typingStop(ChatPrincipal principal, @Valid @Payload TypingRequest request) {
		presenceService.typing(principal, request.conversationId(), false);
	}

	@MessageMapping("/messages.missed")
	@SendToUser("/queue/messages")
	public List<MissedMessagesResponse> missedMessages(
			ChatPrincipal principal,
			@Valid @Payload MissedMessagesRequest request) {
		int pageSize = request.sizePerConversation() <= 0 ? 500 : request.sizePerConversation();
		return request.conversations().stream()
				.map(cursor -> new MissedMessagesResponse(
						cursor.conversationId(),
						cursor.lastReceivedSeq(),
						messageService.missed(
								principal.userId(),
								cursor.conversationId(),
								cursor.lastReceivedSeq(),
								pageSize)))
				.toList();
	}

	@MessageExceptionHandler
	@SendToUser("/queue/errors")
	public WebSocketErrorResponse handleException(Exception ex) {
		return WebSocketErrorResponse.of(ex.getMessage() == null ? "Unexpected WebSocket error" : ex.getMessage());
	}
}
