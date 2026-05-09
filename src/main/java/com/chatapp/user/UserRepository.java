package com.chatapp.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<ChatUser, UUID> {

	boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);

	boolean existsByUsernameIgnoreCaseAndDeletedAtIsNull(String username);

	Optional<ChatUser> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);

	Optional<ChatUser> findByIdAndDeletedAtIsNull(UUID id);

	List<ChatUser> findTop20ByUsernameContainingIgnoreCaseAndDeletedAtIsNullOrderByUsernameAsc(String username);

	@Query("""
			select u
			from ChatUser u
			where :query is null
			   or lower(u.username) like lower(concat('%', :query, '%'))
			   or lower(u.email) like lower(concat('%', :query, '%'))
			   or lower(coalesce(u.displayName, '')) like lower(concat('%', :query, '%'))
			order by u.createdAt desc
			""")
	Page<ChatUser> searchForAdmin(@Param("query") String query, Pageable pageable);

	long countByDeletedAtIsNull();

	long countByDeletedAtIsNotNull();

	@Query(value = """
			select id
			from users
			where deleted_at < :cutoff
			order by deleted_at asc
			limit :limit
			""", nativeQuery = true)
	List<UUID> findSoftDeletedIdsBefore(@Param("cutoff") java.time.Instant cutoff, @Param("limit") int limit);

	@Modifying
	@Query(value = "delete from message_delivery where user_id in (:userIds)", nativeQuery = true)
	int deleteDeliveryRowsForUsers(@Param("userIds") List<UUID> userIds);

	@Modifying
	@Query(value = "delete from conversation_members where user_id in (:userIds)", nativeQuery = true)
	int deleteMembershipRowsForUsers(@Param("userIds") List<UUID> userIds);

	@Modifying
	@Query(value = "update messages set sender_id = null where sender_id in (:userIds)", nativeQuery = true)
	int nullMessageSenderForUsers(@Param("userIds") List<UUID> userIds);

	@Modifying
	@Query(value = "update conversations set created_by = null where created_by in (:userIds)", nativeQuery = true)
	int nullConversationCreatorForUsers(@Param("userIds") List<UUID> userIds);

	@Modifying
	@Query(value = "delete from users where id in (:userIds)", nativeQuery = true)
	int hardDeleteUsers(@Param("userIds") List<UUID> userIds);
}
