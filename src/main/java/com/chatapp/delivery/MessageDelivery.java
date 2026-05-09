package com.chatapp.delivery;

import com.chatapp.message.Message;
import com.chatapp.message.MessageStatus;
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
@Table(name = "message_delivery")
@Getter
@Setter
@NoArgsConstructor
public class MessageDelivery {

	@EmbeddedId
	private MessageDeliveryId id;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("messageId")
	@JoinColumn(name = "message_id")
	private Message message;

	@ManyToOne(fetch = FetchType.LAZY)
	@MapsId("userId")
	@JoinColumn(name = "user_id")
	private ChatUser user;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, columnDefinition = "VARCHAR(20)")
	private MessageStatus status;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	public MessageDelivery(Message message, ChatUser user, MessageStatus status) {
		this.message = message;
		this.user = user;
		this.status = status;
		if (message.getId() != null && user.getId() != null) {
			this.id = new MessageDeliveryId(message.getId(), user.getId());
		}
	}

	@PrePersist
	void prePersist() {
		if (updatedAt == null) {
			updatedAt = Instant.now();
		}
		if (id == null && message != null && user != null) {
			id = new MessageDeliveryId(message.getId(), user.getId());
		}
	}
}
