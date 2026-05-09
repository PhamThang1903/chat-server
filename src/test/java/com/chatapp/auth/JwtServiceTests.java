package com.chatapp.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTests {

	@Test
	void createsAndParsesAccessTokenWithDeviceType() {
		JwtService jwtService = new JwtService(new JwtProperties(
				"missing/private.pem",
				"missing/public.pem",
				15,
				7));
		jwtService.loadKeys();

		UUID userId = UUID.randomUUID();
		String token = jwtService.createAccessToken(userId, DeviceType.MOBILE);

		ChatPrincipal principal = jwtService.parseAccessToken(token);

		assertThat(principal.userId()).isEqualTo(userId);
		assertThat(principal.deviceType()).isEqualTo(DeviceType.MOBILE);
		assertThat(principal.roles()).containsExactly("ROLE_USER");
		assertThat(jwtService.accessTokenExpiresInSeconds()).isEqualTo(900);
	}

	@Test
	void createsAndParsesAdminRoleClaim() {
		JwtService jwtService = new JwtService(new JwtProperties(
				"missing/private.pem",
				"missing/public.pem",
				15,
				7));
		jwtService.loadKeys();

		UUID userId = UUID.randomUUID();
		String token = jwtService.createAccessToken(userId, DeviceType.WEB, List.of("ADMIN"));

		ChatPrincipal principal = jwtService.parseAccessToken(token);

		assertThat(principal.userId()).isEqualTo(userId);
		assertThat(principal.deviceType()).isEqualTo(DeviceType.WEB);
		assertThat(principal.roles()).containsExactly("ROLE_ADMIN");
	}

	@Test
	void rejectsUnsignedTokens() {
		JwtService jwtService = new JwtService(new JwtProperties(
				"missing/private.pem",
				"missing/public.pem",
				15,
				7));
		jwtService.loadKeys();
		String header = base64Url("{\"alg\":\"none\",\"typ\":\"JWT\"}");
		String payload = base64Url("{\"sub\":\"" + UUID.randomUUID() + "\",\"deviceType\":\"WEB\",\"roles\":[\"USER\"]}");
		String unsignedToken = header + "." + payload + ".";

		assertThatThrownBy(() -> jwtService.parseAccessToken(unsignedToken))
				.isInstanceOf(InvalidTokenException.class);
	}

	@Test
	void rejectsAlgorithmTampering() {
		JwtService jwtService = new JwtService(new JwtProperties(
				"missing/private.pem",
				"missing/public.pem",
				15,
				7));
		jwtService.loadKeys();
		String token = jwtService.createAccessToken(UUID.randomUUID(), DeviceType.WEB);
		String[] parts = token.split("\\.");
		String hs256Header = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
		String tamperedToken = hs256Header + "." + parts[1] + "." + parts[2];

		assertThatThrownBy(() -> jwtService.parseAccessToken(tamperedToken))
				.isInstanceOf(InvalidTokenException.class);
	}

	private static String base64Url(String json) {
		return Base64.getUrlEncoder()
				.withoutPadding()
				.encodeToString(json.getBytes(StandardCharsets.UTF_8));
	}
}
