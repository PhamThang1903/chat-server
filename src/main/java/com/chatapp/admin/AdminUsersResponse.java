package com.chatapp.admin;

import java.util.List;

public record AdminUsersResponse(
		List<AdminUserResponse> users,
		int page,
		int size,
		long total,
		int totalPages) {
}
