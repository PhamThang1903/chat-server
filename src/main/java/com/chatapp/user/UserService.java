package com.chatapp.user;

import com.chatapp.common.NotFoundException;
import com.chatapp.websocket.PresenceService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

	private final UserRepository userRepository;
	private final PresenceService presenceService;

	@Transactional(readOnly = true)
	public ChatUser getActiveUser(UUID userId) {
		return userRepository.findByIdAndDeletedAtIsNull(userId)
				.orElseThrow(() -> new NotFoundException("User not found"));
	}

	@Transactional(readOnly = true)
	public UserResponse getProfile(UUID userId) {
		ChatUser user = getActiveUser(userId);
		return UserResponse.from(user, presenceService.isOnline(user.getId()));
	}

	@Transactional(readOnly = true)
	public List<UserResponse> search(String query) {
		if (query == null || query.isBlank()) {
			return List.of();
		}
		return userRepository.findTop20ByUsernameContainingIgnoreCaseAndDeletedAtIsNullOrderByUsernameAsc(query.trim())
				.stream()
				.map(user -> UserResponse.from(user, presenceService.isOnline(user.getId())))
				.toList();
	}

	@Transactional
	public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
		ChatUser user = getActiveUser(userId);
		user.setDisplayName(request.displayName());
		user.setAvatarUrl(request.avatarUrl());
		return UserResponse.from(user, presenceService.isOnline(user.getId()));
	}
}
