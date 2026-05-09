package com.chatapp.delivery;

import com.chatapp.message.MessageStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageDeliveryRepository extends JpaRepository<MessageDelivery, MessageDeliveryId> {

	Optional<MessageDelivery> findByMessage_IdAndUser_Id(UUID messageId, UUID userId);

	@Query("""
			select count(d)
			from MessageDelivery d
			where d.message.id = :messageId
			  and d.user.id <> d.message.sender.id
			""")
	long countRecipients(@Param("messageId") UUID messageId);

	@Query("""
			select count(d)
			from MessageDelivery d
			where d.message.id = :messageId
			  and d.user.id <> d.message.sender.id
			  and d.status in :statuses
			""")
	long countRecipientsWithStatusIn(
			@Param("messageId") UUID messageId,
			@Param("statuses") List<MessageStatus> statuses);

	@Query("""
			select m.id
			from Message m
			join MessageDelivery d on d.message = m
			where m.conversation.id = :conversationId
			  and m.deletedAt is null
			  and m.sequenceNumber <= :upToSeqNumber
			  and m.sender.id <> :readerId
			  and d.user.id = :readerId
			  and d.status <> com.chatapp.message.MessageStatus.READ
			order by m.sequenceNumber asc
			""")
	List<UUID> findUnreadMessageIdsForReader(
			@Param("conversationId") UUID conversationId,
			@Param("upToSeqNumber") long upToSeqNumber,
			@Param("readerId") UUID readerId);

	@Modifying
	@Query("""
			update MessageDelivery d
			set d.status = :status,
				d.updatedAt = :updatedAt
			where d.user.id = :readerId
			  and d.status <> :status
			  and d.message.id in (
				  select m.id
				  from Message m
				  where m.conversation.id = :conversationId
				    and m.deletedAt is null
				    and m.sequenceNumber <= :upToSeqNumber
				    and m.sender.id <> :readerId
			  )
			""")
	int markReadUpTo(
			@Param("conversationId") UUID conversationId,
			@Param("readerId") UUID readerId,
			@Param("upToSeqNumber") long upToSeqNumber,
			@Param("status") MessageStatus status,
			@Param("updatedAt") Instant updatedAt);
}
