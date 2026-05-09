package com.chatapp.conversation;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

	@Query("""
			select c
			from Conversation c
			join ConversationMember cm on cm.conversation = c
			where cm.user.id = :userId
			order by coalesce(c.lastMessageAt, c.createdAt) desc
			""")
	Page<Conversation> findConversationsForUser(@Param("userId") UUID userId, Pageable pageable);

	@Query("""
			select c
			from Conversation c
			where c.type = com.chatapp.conversation.ConversationType.DIRECT
			  and exists (
			      select 1 from ConversationMember cm
			      where cm.conversation = c and cm.user.id = :firstUserId
			  )
			  and exists (
			      select 1 from ConversationMember cm
			      where cm.conversation = c and cm.user.id = :secondUserId
			  )
			  and (
			      select count(cm) from ConversationMember cm
			      where cm.conversation = c
			  ) = 2
			""")
	Optional<Conversation> findDirectConversation(
			@Param("firstUserId") UUID firstUserId,
			@Param("secondUserId") UUID secondUserId);
}
