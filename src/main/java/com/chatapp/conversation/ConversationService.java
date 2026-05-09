package com.chatapp.conversation;

import com.chatapp.common.BadRequestException;
import com.chatapp.common.ForbiddenException;
import com.chatapp.common.NotFoundException;
import com.chatapp.user.ChatUser;
import com.chatapp.user.UserRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConversationService {

	private static final int GROUP_MAX_MEMBERS = 200;

	private final ConversationRepository conversationRepository;
	private final ConversationMemberRepository memberRepository;
	private final UserRepository userRepository;

	@Transactional
	public ConversationResponse createOrGetDirect(UUID currentUserId, CreateDirectConversationRequest request) {
		if (currentUserId.equals(request.userId())) {
			throw new BadRequestException("Cannot create a direct conversation with yourself");
		}
		ChatUser currentUser = getUser(currentUserId);
		ChatUser otherUser = getUser(request.userId());

		return conversationRepository.findDirectConversation(currentUserId, request.userId())
				.map(conversation -> toResponse(conversation, currentUserId))
				.orElseGet(() -> {
					Conversation conversation = new Conversation();
					conversation.setType(ConversationType.DIRECT);
					conversation.setCreatedBy(currentUser);
					Conversation saved = conversationRepository.saveAndFlush(conversation);
					memberRepository.save(new ConversationMember(saved, currentUser, MemberRole.MEMBER));
					memberRepository.save(new ConversationMember(saved, otherUser, MemberRole.MEMBER));
					return toResponse(saved, currentUserId);
				});
	}

	@Transactional
	public ConversationResponse createGroup(UUID currentUserId, CreateGroupConversationRequest request) {
		ChatUser creator = getUser(currentUserId);
		Set<UUID> memberIds = distinctUserIds(request.memberIds());
		memberIds.add(currentUserId);
		if (memberIds.size() > GROUP_MAX_MEMBERS) {
			throw new BadRequestException("Group conversations support at most 200 members");
		}
		List<ChatUser> users = loadUsers(memberIds);

		Conversation conversation = new Conversation();
		conversation.setType(ConversationType.GROUP);
		conversation.setName(request.name().trim());
		conversation.setAvatarUrl(request.avatarUrl());
		conversation.setCreatedBy(creator);
		Conversation saved = conversationRepository.saveAndFlush(conversation);

		for (ChatUser user : users) {
			MemberRole role = user.getId().equals(currentUserId) ? MemberRole.OWNER : MemberRole.MEMBER;
			memberRepository.save(new ConversationMember(saved, user, role));
		}
		return toResponse(saved, currentUserId);
	}

	@Transactional(readOnly = true)
	public Page<ConversationResponse> list(UUID currentUserId, Pageable pageable) {
		return conversationRepository.findConversationsForUser(currentUserId, pageable)
				.map(conversation -> toResponse(conversation, currentUserId));
	}

	@Transactional(readOnly = true)
	public ConversationResponse getDetail(UUID currentUserId, UUID conversationId) {
		requireMembership(conversationId, currentUserId);
		return toResponse(getConversation(conversationId), currentUserId);
	}

	@Transactional
	public ConversationResponse updateGroup(UUID currentUserId, UUID conversationId, UpdateConversationRequest request) {
		Conversation conversation = getConversation(conversationId);
		ConversationMember currentMember = requireMembership(conversationId, currentUserId);
		requireGroup(conversation);
		requireManager(currentMember);

		if (request.name() != null) {
			if (request.name().isBlank()) {
				throw new BadRequestException("Group name cannot be blank");
			}
			conversation.setName(request.name().trim());
		}
		if (request.avatarUrl() != null) {
			conversation.setAvatarUrl(request.avatarUrl());
		}
		return toResponse(conversation, currentUserId);
	}

	@Transactional
	public void leave(UUID currentUserId, UUID conversationId) {
		Conversation conversation = getConversation(conversationId);
		ConversationMember currentMember = requireMembership(conversationId, currentUserId);
		memberRepository.delete(currentMember);

		List<ConversationMember> remaining = memberRepository.findByConversation_IdOrderByJoinedAtAsc(conversationId);
		if (remaining.isEmpty()) {
			conversationRepository.delete(conversation);
			return;
		}
		if (currentMember.getRole() == MemberRole.OWNER && remaining.stream().noneMatch(member -> member.getRole() == MemberRole.OWNER)) {
			remaining.getFirst().setRole(MemberRole.OWNER);
		}
	}

	@Transactional(readOnly = true)
	public List<ConversationMemberResponse> listMembers(UUID currentUserId, UUID conversationId) {
		requireMembership(conversationId, currentUserId);
		return memberRepository.findByConversation_IdOrderByJoinedAtAsc(conversationId)
				.stream()
				.map(ConversationMemberResponse::from)
				.toList();
	}

	@Transactional
	public List<ConversationMemberResponse> addMembers(UUID currentUserId, UUID conversationId, AddMembersRequest request) {
		Conversation conversation = getConversation(conversationId);
		ConversationMember currentMember = requireMembership(conversationId, currentUserId);
		requireGroup(conversation);
		requireManager(currentMember);

		Set<UUID> requestedIds = distinctUserIds(request.userIds());
		long currentCount = memberRepository.countByConversation_Id(conversationId);
		List<UUID> existingIds = memberRepository.findUserIdsByConversationId(conversationId);
		requestedIds.removeAll(existingIds);
		if (currentCount + requestedIds.size() > GROUP_MAX_MEMBERS) {
			throw new BadRequestException("Group conversations support at most 200 members");
		}

		for (ChatUser user : loadUsers(requestedIds)) {
			memberRepository.save(new ConversationMember(conversation, user, MemberRole.MEMBER));
		}
		return listMembers(currentUserId, conversationId);
	}

	@Transactional
	public void removeMember(UUID currentUserId, UUID conversationId, UUID targetUserId) {
		Conversation conversation = getConversation(conversationId);
		ConversationMember currentMember = requireMembership(conversationId, currentUserId);
		ConversationMember targetMember = requireMembership(conversationId, targetUserId);
		requireGroup(conversation);
		requireManager(currentMember);
		if (targetMember.getRole() == MemberRole.OWNER && currentMember.getRole() != MemberRole.OWNER) {
			throw new ForbiddenException("Only an owner can remove another owner");
		}

		memberRepository.delete(targetMember);
		List<ConversationMember> remaining = memberRepository.findByConversation_IdOrderByJoinedAtAsc(conversationId);
		if (remaining.isEmpty()) {
			conversationRepository.delete(conversation);
			return;
		}
		if (targetMember.getRole() == MemberRole.OWNER && remaining.stream().noneMatch(member -> member.getRole() == MemberRole.OWNER)) {
			remaining.getFirst().setRole(MemberRole.OWNER);
		}
	}

	@Transactional
	public ConversationMemberResponse changeRole(
			UUID currentUserId,
			UUID conversationId,
			UUID targetUserId,
			ChangeMemberRoleRequest request) {
		Conversation conversation = getConversation(conversationId);
		ConversationMember currentMember = requireMembership(conversationId, currentUserId);
		ConversationMember targetMember = requireMembership(conversationId, targetUserId);
		requireGroup(conversation);
		if (currentMember.getRole() != MemberRole.OWNER) {
			throw new ForbiddenException("Only an owner can change member roles");
		}
		if (targetMember.getRole() == MemberRole.OWNER
				&& request.role() != MemberRole.OWNER
				&& ownerCount(conversationId) == 1) {
			throw new BadRequestException("Cannot demote the last owner");
		}
		targetMember.setRole(request.role());
		return ConversationMemberResponse.from(targetMember);
	}

	private ConversationResponse toResponse(Conversation conversation, UUID currentUserId) {
		ConversationMember currentMember = memberRepository.findByConversation_IdAndUser_Id(conversation.getId(), currentUserId)
				.orElseThrow(() -> new ForbiddenException("You are not a member of this conversation"));
		long memberCount = memberRepository.countByConversation_Id(conversation.getId());
		UUID createdBy = conversation.getCreatedBy() == null ? null : conversation.getCreatedBy().getId();
		return new ConversationResponse(
				conversation.getId(),
				conversation.getType(),
				conversation.getName(),
				conversation.getAvatarUrl(),
				createdBy,
				conversation.getCreatedAt(),
				conversation.getLastMessageAt(),
				memberCount,
				currentMember.getRole(),
				null);
	}

	private Conversation getConversation(UUID conversationId) {
		return conversationRepository.findById(conversationId)
				.orElseThrow(() -> new NotFoundException("Conversation not found"));
	}

	private ChatUser getUser(UUID userId) {
		return userRepository.findByIdAndDeletedAtIsNull(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));
	}

	private ConversationMember requireMembership(UUID conversationId, UUID userId) {
		return memberRepository.findByConversation_IdAndUser_Id(conversationId, userId)
				.orElseThrow(() -> new ForbiddenException("You are not a member of this conversation"));
	}

	private void requireGroup(Conversation conversation) {
		if (conversation.getType() != ConversationType.GROUP) {
			throw new BadRequestException("Operation is only supported for group conversations");
		}
	}

	private void requireManager(ConversationMember member) {
		if (!member.getRole().canManageGroup()) {
			throw new ForbiddenException("Only an owner or admin can manage this group");
		}
	}

	private long ownerCount(UUID conversationId) {
		return memberRepository.findByConversation_IdOrderByJoinedAtAsc(conversationId)
				.stream()
				.filter(member -> member.getRole() == MemberRole.OWNER)
				.count();
	}

	private Set<UUID> distinctUserIds(List<UUID> userIds) {
		Set<UUID> distinct = new LinkedHashSet<>();
		for (UUID userId : userIds) {
			if (userId == null) {
				throw new BadRequestException("User IDs cannot contain null values");
			}
			distinct.add(userId);
		}
		return distinct;
	}

	private List<ChatUser> loadUsers(Set<UUID> userIds) {
		List<ChatUser> users = userRepository.findAllById(userIds)
				.stream()
				.filter(user -> user.getDeletedAt() == null)
				.toList();
		if (users.size() != userIds.size()) {
			throw new NotFoundException("One or more users were not found");
		}
		return users;
	}
}
