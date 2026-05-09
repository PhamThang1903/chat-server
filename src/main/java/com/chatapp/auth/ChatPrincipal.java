package com.chatapp.auth;

import java.security.Principal;
import java.util.List;
import java.util.UUID;

public record ChatPrincipal(UUID userId, DeviceType deviceType, List<String> roles) implements Principal {

	public ChatPrincipal {
		roles = roles == null ? List.of("ROLE_USER") : List.copyOf(roles);
	}

	public ChatPrincipal(UUID userId, DeviceType deviceType) {
		this(userId, deviceType, List.of("ROLE_USER"));
	}

	@Override
	public String getName() {
		return userId.toString();
	}
}
