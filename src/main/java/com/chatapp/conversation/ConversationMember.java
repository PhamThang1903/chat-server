package com.chatapp.conversation;

import com.chatapp.user.ChatUser;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "conversation_members")
@Getter
@Setter
@NoArgsConstructor
public class ConversationMember {

	@EmbeddedId
	private ConversationMemberId id;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("conversationId")
	@JoinColumn(name = "conversation_id")
	private Conversation conversation;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("userId")
	@JoinColumn(name = "user_id")
	private ChatUser user;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, columnDefinition = "VARCHAR(20)")
	private MemberRole role = MemberRole.MEMBER;

	@Column(name = "joined_at", nullable = false, updatable = false)
	private Instant joinedAt;

	@Column(name = "last_read_seq", nullable = false)
	private long lastReadSeq;

	public ConversationMember(Conversation conversation, ChatUser user, MemberRole role) {
		this.conversation = conversation;
		this.user = user;
		this.role = role;
		if (conversation.getId() != null && user.getId() != null) {
			this.id = new ConversationMemberId(conversation.getId(), user.getId());
		}
	}

	@PrePersist
	void prePersist() {
		if (joinedAt == null) {
			joinedAt = Instant.now();
		}
		if (id == null && conversation != null && user != null) {
			id = new ConversationMemberId(conversation.getId(), user.getId());
		}
	}
}
