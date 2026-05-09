package com.chatapp.conversation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationMemberRepository extends JpaRepository<ConversationMember, ConversationMemberId> {

	Optional<ConversationMember> findByConversation_IdAndUser_Id(UUID conversationId, UUID userId);

	boolean existsByConversation_IdAndUser_Id(UUID conversationId, UUID userId);

	long countByConversation_Id(UUID conversationId);

	List<ConversationMember> findByConversation_IdOrderByJoinedAtAsc(UUID conversationId);

	@Query("""
			select cm.user.id
			from ConversationMember cm
			where cm.conversation.id = :conversationId
			""")
	List<UUID> findUserIdsByConversationId(@Param("conversationId") UUID conversationId);

	@Query("""
			select distinct other.user.id
			from ConversationMember self
			join ConversationMember other on other.conversation = self.conversation
			where self.user.id = :userId
			  and other.user.id <> :userId
			""")
	List<UUID> findContactUserIds(@Param("userId") UUID userId);
}
