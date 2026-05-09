package com.chatapp.conversation;

import static org.assertj.core.api.Assertions.assertThat;

import com.chatapp.delivery.MessageDelivery;
import com.chatapp.delivery.MessageDeliveryRepository;
import com.chatapp.message.Message;
import com.chatapp.message.MessageRepository;
import com.chatapp.message.MessageStatus;
import com.chatapp.message.MessageType;
import com.chatapp.user.ChatUser;
import com.chatapp.user.UserRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
		"spring.flyway.enabled=false",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.url=jdbc:h2:mem:chatapptest;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;INIT=CREATE DOMAIN IF NOT EXISTS JSONB AS JSON",
		"spring.datasource.username=sa",
		"spring.datasource.password="
})
class ConversationRepositoryTests {

	@Autowired
	private ConversationRepository conversationRepository;

	@Autowired
	private ConversationMemberRepository memberRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private MessageRepository messageRepository;

	@Autowired
	private MessageDeliveryRepository deliveryRepository;

	@Test
	void findsExistingDirectConversationForExactlyTwoMembers() {
		ChatUser first = user("first");
		ChatUser second = user("second");

		Conversation conversation = new Conversation();
		conversation.setType(ConversationType.DIRECT);
		conversation.setCreatedBy(first);
		Conversation saved = conversationRepository.saveAndFlush(conversation);
		memberRepository.save(new ConversationMember(saved, first, MemberRole.MEMBER));
		memberRepository.save(new ConversationMember(saved, second, MemberRole.MEMBER));
		memberRepository.flush();

		assertThat(conversationRepository.findDirectConversation(first.getId(), second.getId()))
				.contains(saved);
		assertThat(conversationRepository.findConversationsForUser(first.getId(), PageRequest.of(0, 10)))
				.hasSize(1);
	}

	@Test
	void persistsMessagesAndDeliveryRows() {
		ChatUser first = user("sender");
		ChatUser second = user("recipient");
		Conversation conversation = new Conversation();
		conversation.setType(ConversationType.DIRECT);
		conversation.setCreatedBy(first);
		Conversation savedConversation = conversationRepository.saveAndFlush(conversation);
		memberRepository.save(new ConversationMember(savedConversation, first, MemberRole.MEMBER));
		memberRepository.save(new ConversationMember(savedConversation, second, MemberRole.MEMBER));

		Message message = new Message();
		message.setConversation(savedConversation);
		message.setSender(first);
		message.setType(MessageType.TEXT);
		message.setContent("hello");
		message.setSequenceNumber(1);
		message.setStatus(MessageStatus.SENT);
		Message savedMessage = messageRepository.saveAndFlush(message);
		deliveryRepository.save(new MessageDelivery(savedMessage, first, MessageStatus.SENT));
		deliveryRepository.save(new MessageDelivery(savedMessage, second, MessageStatus.SENT));
		deliveryRepository.flush();

		assertThat(messageRepository.findPageBeforeSequence(savedConversation.getId(), null, PageRequest.of(0, 10)))
				.extracting(Message::getSequenceNumber)
				.containsExactly(1L);
		assertThat(deliveryRepository.findAll()).hasSize(2);
	}

	@Test
	void batchMarksReadAndCountsRecipientDeliveryStatus() {
		ChatUser sender = user("batch-sender");
		ChatUser firstRecipient = user("batch-recipient-1");
		ChatUser secondRecipient = user("batch-recipient-2");
		Conversation conversation = new Conversation();
		conversation.setType(ConversationType.GROUP);
		conversation.setCreatedBy(sender);
		Conversation savedConversation = conversationRepository.saveAndFlush(conversation);
		memberRepository.save(new ConversationMember(savedConversation, sender, MemberRole.OWNER));
		memberRepository.save(new ConversationMember(savedConversation, firstRecipient, MemberRole.MEMBER));
		memberRepository.save(new ConversationMember(savedConversation, secondRecipient, MemberRole.MEMBER));

		Message firstMessage = message(savedConversation, sender, 1);
		Message secondMessage = message(savedConversation, sender, 2);
		for (Message message : new Message[] { firstMessage, secondMessage }) {
			deliveryRepository.save(new MessageDelivery(message, sender, MessageStatus.SENT));
			deliveryRepository.save(new MessageDelivery(message, firstRecipient, MessageStatus.DELIVERED));
			deliveryRepository.save(new MessageDelivery(message, secondRecipient, MessageStatus.SENT));
		}
		deliveryRepository.flush();

		assertThat(deliveryRepository.countRecipients(firstMessage.getId())).isEqualTo(2);
		assertThat(deliveryRepository.countRecipientsWithStatusIn(
				firstMessage.getId(),
				java.util.List.of(MessageStatus.DELIVERED, MessageStatus.READ))).isEqualTo(1);

		assertThat(deliveryRepository.findUnreadMessageIdsForReader(
				savedConversation.getId(),
				2,
				firstRecipient.getId())).containsExactly(firstMessage.getId(), secondMessage.getId());
		assertThat(deliveryRepository.markReadUpTo(
				savedConversation.getId(),
				firstRecipient.getId(),
				2,
				MessageStatus.READ,
				Instant.now())).isEqualTo(2);
		assertThat(deliveryRepository.markReadUpTo(
				savedConversation.getId(),
				firstRecipient.getId(),
				2,
				MessageStatus.READ,
				Instant.now())).isZero();
		assertThat(deliveryRepository.countRecipientsWithStatusIn(firstMessage.getId(), java.util.List.of(MessageStatus.READ)))
				.isEqualTo(1);
	}

	@Test
	void findsMissedMessagesAfterSequenceInAscendingOrder() {
		ChatUser sender = user("missed-sender");
		ChatUser recipient = user("missed-recipient");
		Conversation conversation = new Conversation();
		conversation.setType(ConversationType.DIRECT);
		conversation.setCreatedBy(sender);
		Conversation savedConversation = conversationRepository.saveAndFlush(conversation);
		memberRepository.save(new ConversationMember(savedConversation, sender, MemberRole.MEMBER));
		memberRepository.save(new ConversationMember(savedConversation, recipient, MemberRole.MEMBER));

		message(savedConversation, sender, 1);
		Message second = message(savedConversation, sender, 2);
		Message third = message(savedConversation, sender, 3);

		assertThat(messageRepository.findMissedAfterSequence(
				savedConversation.getId(),
				1,
				PageRequest.of(0, 10)))
				.extracting(Message::getId)
				.containsExactly(second.getId(), third.getId());
	}

	private Message message(Conversation conversation, ChatUser sender, long sequenceNumber) {
		Message message = new Message();
		message.setConversation(conversation);
		message.setSender(sender);
		message.setType(MessageType.TEXT);
		message.setContent("hello " + sequenceNumber);
		message.setSequenceNumber(sequenceNumber);
		message.setStatus(MessageStatus.SENT);
		return messageRepository.saveAndFlush(message);
	}

	private ChatUser user(String username) {
		ChatUser user = new ChatUser();
		user.setUsername(username);
		user.setEmail(username + "-" + UUID.randomUUID() + "@example.com");
		user.setPasswordHash("hash");
		return userRepository.saveAndFlush(user);
	}
}
