package com.chatapp.message;

import com.chatapp.common.BadRequestException;
import com.chatapp.common.ForbiddenException;
import com.chatapp.common.NotFoundException;
import com.chatapp.conversation.Conversation;
import com.chatapp.conversation.ConversationMemberRepository;
import com.chatapp.conversation.ConversationRepository;
import com.chatapp.delivery.DeliveryStatusService;
import com.chatapp.delivery.MessageDelivery;
import com.chatapp.delivery.MessageDeliveryRepository;
import com.chatapp.kafka.DeliveryEvent;
import com.chatapp.kafka.DeliveryProducer;
import com.chatapp.kafka.MessageEvent;
import com.chatapp.kafka.MessageProducer;
import com.chatapp.search.SearchIndexProducer;
import com.chatapp.user.ChatUser;
import com.chatapp.user.UserRepository;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(MessageProperties.class)
public class MessageService {

	private final MessageRepository messageRepository;
	private final MessageDeliveryRepository deliveryRepository;
	private final ConversationRepository conversationRepository;
	private final ConversationMemberRepository memberRepository;
	private final UserRepository userRepository;
	private final SequenceService sequenceService;
	private final MessageProducer messageProducer;
	private final DeliveryProducer deliveryProducer;
	private final DeliveryStatusService deliveryStatusService;
	private final MessageProperties messageProperties;
	private final SearchIndexProducer searchIndexProducer;

	@Transactional
	public MessageResponse sendText(UUID currentUserId, UUID conversationId, SendMessageRequest request) {
		if (request.type() != MessageType.TEXT) {
			throw new BadRequestException("REST send currently supports TEXT messages only");
		}
		if (!memberRepository.existsByConversation_IdAndUser_Id(conversationId, currentUserId)) {
			throw new ForbiddenException("You are not a member of this conversation");
		}

		Conversation conversation = conversationRepository.findById(conversationId)
				.orElseThrow(() -> new NotFoundException("Conversation not found"));
		ChatUser sender = userRepository.findByIdAndDeletedAtIsNull(currentUserId)
				.orElseThrow(() -> new NotFoundException("User not found"));

		Message replyTo = null;
		if (request.replyToId() != null) {
			replyTo = messageRepository.findByIdAndDeletedAtIsNull(request.replyToId())
					.filter(message -> message.getConversation().getId().equals(conversationId))
					.orElseThrow(() -> new BadRequestException("Reply target is not in this conversation"));
		}

		Message message = new Message();
		message.setConversation(conversation);
		message.setSender(sender);
		message.setType(MessageType.TEXT);
		message.setContent(request.content().trim());
		message.setSequenceNumber(sequenceService.next(conversationId));
		message.setStatus(MessageStatus.SENT);
		message.setReplyTo(replyTo);
		message.setExpiresAt(Instant.now().plus(messageProperties.ttl()));
		Message saved = messageRepository.saveAndFlush(message);

		List<UUID> memberIds = memberRepository.findUserIdsByConversationId(conversationId);
		List<ChatUser> members = userRepository.findAllById(memberIds);
		deliveryRepository.saveAll(members.stream()
				.map(member -> new MessageDelivery(saved, member, MessageStatus.SENT))
				.toList());
		conversation.setLastMessageAt(saved.getCreatedAt());

		MessageResponse response = MessageResponse.from(
				saved,
				request.clientTempId(),
				deliveryStatusService.summarize(saved.getId()));
		messageProducer.publish(MessageEvent.from(response));
		return response;
	}

	@Transactional
	public MessageResponse sendAttachment(
			UUID currentUserId,
			UUID conversationId,
			MessageType type,
			Map<String, Object> metadata,
			String clientTempId) {
		if (type != MessageType.IMAGE && type != MessageType.FILE) {
			throw new BadRequestException("Attachment messages must be IMAGE or FILE");
		}
		if (!memberRepository.existsByConversation_IdAndUser_Id(conversationId, currentUserId)) {
			throw new ForbiddenException("You are not a member of this conversation");
		}

		Conversation conversation = conversationRepository.findById(conversationId)
				.orElseThrow(() -> new NotFoundException("Conversation not found"));
		ChatUser sender = userRepository.findByIdAndDeletedAtIsNull(currentUserId)
				.orElseThrow(() -> new NotFoundException("User not found"));

		Message message = new Message();
		message.setConversation(conversation);
		message.setSender(sender);
		message.setType(type);
		message.setMetadata(metadata);
		message.setSequenceNumber(sequenceService.next(conversationId));
		message.setStatus(MessageStatus.SENT);
		message.setExpiresAt(Instant.now().plus(messageProperties.ttl()));
		Message saved = messageRepository.saveAndFlush(message);

		List<UUID> memberIds = memberRepository.findUserIdsByConversationId(conversationId);
		List<ChatUser> members = userRepository.findAllById(memberIds);
		deliveryRepository.saveAll(members.stream()
				.map(member -> new MessageDelivery(saved, member, MessageStatus.SENT))
				.toList());
		conversation.setLastMessageAt(saved.getCreatedAt());

		MessageResponse response = MessageResponse.from(
				saved,
				clientTempId,
				deliveryStatusService.summarize(saved.getId()));
		messageProducer.publish(MessageEvent.from(response));
		return response;
	}

	@Transactional(readOnly = true)
	public MessagePageResponse list(UUID currentUserId, UUID conversationId, Long beforeSeq, int size) {
		if (!memberRepository.existsByConversation_IdAndUser_Id(conversationId, currentUserId)) {
			throw new ForbiddenException("You are not a member of this conversation");
		}
		int pageSize = Math.min(Math.max(size, 1), 100);
		List<Message> newestFirst = messageRepository.findPageBeforeSequence(
				conversationId,
				beforeSeq,
				PageRequest.of(0, pageSize));
		Collections.reverse(newestFirst);
		List<MessageResponse> messages = newestFirst.stream()
				.map(message -> MessageResponse.from(message, null, deliveryStatusService.summarize(message.getId())))
				.toList();
		Long nextBeforeSeq = messages.isEmpty() ? null : messages.getFirst().sequenceNumber();
		return new MessagePageResponse(messages, nextBeforeSeq);
	}

	@Transactional(readOnly = true)
	public List<MessageResponse> missed(UUID currentUserId, UUID conversationId, long afterSeq, int size) {
		if (!memberRepository.existsByConversation_IdAndUser_Id(conversationId, currentUserId)) {
			throw new ForbiddenException("You are not a member of this conversation");
		}
		int pageSize = Math.min(Math.max(size, 1), 500);
		return messageRepository.findMissedAfterSequence(conversationId, afterSeq, PageRequest.of(0, pageSize))
				.stream()
				.map(message -> MessageResponse.from(message, null, deliveryStatusService.summarize(message.getId())))
				.toList();
	}

	@Transactional
	public DeliveryEvent markRead(UUID currentUserId, UUID conversationId, long upToSeqNumber) {
		var member = memberRepository.findByConversation_IdAndUser_Id(conversationId, currentUserId)
				.orElseThrow(() -> new ForbiddenException("You are not a member of this conversation"));
		if (upToSeqNumber > member.getLastReadSeq()) {
			member.setLastReadSeq(upToSeqNumber);
		}

		List<UUID> messageIds = deliveryRepository.findUnreadMessageIdsForReader(
				conversationId,
				upToSeqNumber,
				currentUserId);
		Instant updatedAt = Instant.now();
		deliveryRepository.markReadUpTo(
				conversationId,
				currentUserId,
				upToSeqNumber,
				MessageStatus.READ,
				updatedAt);
		messageIds.forEach(messageId -> deliveryProducer.publish(new DeliveryEvent(
				messageId,
				conversationId,
				MessageStatus.READ,
				currentUserId,
				updatedAt)));
		return new DeliveryEvent(null, conversationId, MessageStatus.READ, currentUserId, updatedAt);
	}

	@Transactional
	public void delete(UUID currentUserId, UUID messageId) {
		Message message = messageRepository.findByIdAndDeletedAtIsNull(messageId)
				.orElseThrow(() -> new NotFoundException("Message not found"));
		if (!message.getSender().getId().equals(currentUserId)) {
			throw new ForbiddenException("Only the sender can delete this message");
		}
		message.setDeletedAt(Instant.now());
		if (message.getType() == MessageType.TEXT) {
			searchIndexProducer.publishDelete(message.getId());
		}
	}
}
