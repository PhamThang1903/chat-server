package com.chatapp.admin;

import com.chatapp.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AdminUserService {

	private static final int MAX_PAGE_SIZE = 100;

	private final UserRepository userRepository;

	@Transactional(readOnly = true)
	public AdminUsersResponse listUsers(int page, int size, String query) {
		int normalizedPage = Math.max(0, page);
		int normalizedSize = Math.max(1, Math.min(size, MAX_PAGE_SIZE));
		String normalizedQuery = StringUtils.hasText(query) ? query.trim() : null;
		Page<AdminUserResponse> users = userRepository.searchForAdmin(
						normalizedQuery,
						PageRequest.of(normalizedPage, normalizedSize))
				.map(AdminUserResponse::from);
		return new AdminUsersResponse(
				users.getContent(),
				users.getNumber(),
				users.getSize(),
				users.getTotalElements(),
				users.getTotalPages());
	}
}
