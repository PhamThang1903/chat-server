package com.chatapp.message;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<Message, UUID> {

	Optional<Message> findByIdAndDeletedAtIsNull(UUID id);

	long countByCreatedAtGreaterThanEqualAndDeletedAtIsNull(java.time.Instant createdAt);

	@Query("""
			select m
			from Message m
			where m.conversation.id = :conversationId
			  and m.deletedAt is null
			  and (:beforeSeq is null or m.sequenceNumber < :beforeSeq)
			order by m.sequenceNumber desc
			""")
	List<Message> findPageBeforeSequence(
			@Param("conversationId") UUID conversationId,
			@Param("beforeSeq") Long beforeSeq,
			Pageable pageable);

	@Query("""
			select m
			from Message m
			where m.conversation.id = :conversationId
			  and m.deletedAt is null
			  and m.sequenceNumber > :afterSeq
			order by m.sequenceNumber asc
			""")
	List<Message> findMissedAfterSequence(
			@Param("conversationId") UUID conversationId,
			@Param("afterSeq") long afterSeq,
			Pageable pageable);

	@Query("""
			select m.id
			from Message m
			where m.conversation.id = :conversationId
			  and m.deletedAt is null
			  and m.sequenceNumber <= :upToSeqNumber
			  and m.sender.id <> :readerId
			order by m.sequenceNumber asc
			""")
	List<UUID> findIdsReadByUser(
			@Param("conversationId") UUID conversationId,
			@Param("upToSeqNumber") long upToSeqNumber,
			@Param("readerId") UUID readerId);

	@Modifying
	@Query(value = """
			delete from messages
			where id in (
			    select id
			    from messages
			    where expires_at < :now
			      and deleted_at is null
			    order by expires_at asc
			    limit :limit
			)
			""", nativeQuery = true)
	int deleteExpiredBatch(@Param("now") java.time.Instant now, @Param("limit") int limit);
}
