package com.chatapp.user;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
		@Size(max = 100) String displayName,
		@Size(max = 2048) String avatarUrl) {
}
