package com.chatapp.auth;

import java.util.List;

public record AuthTokensResponse(
		String accessToken,
		String refreshToken,
		String tokenType,
		long expiresIn,
		DeviceType deviceType,
		List<String> roles) {

	public static AuthTokensResponse bearer(String accessToken, String refreshToken, long expiresIn, DeviceType deviceType) {
		return bearer(accessToken, refreshToken, expiresIn, deviceType, List.of("ROLE_USER"));
	}

	public static AuthTokensResponse bearer(
			String accessToken,
			String refreshToken,
			long expiresIn,
			DeviceType deviceType,
			List<String> roles) {
		return new AuthTokensResponse(accessToken, refreshToken, "Bearer", expiresIn, deviceType, List.copyOf(roles));
	}
}
