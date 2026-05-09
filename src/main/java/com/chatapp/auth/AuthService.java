package com.chatapp.auth;

import com.chatapp.common.ConflictException;
import com.chatapp.user.ChatUser;
import com.chatapp.user.UserRepository;
import com.chatapp.user.UserResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;
	private final SessionEnforcementService sessionEnforcementService;

	@Transactional
	public UserResponse register(RegisterRequest request) {
		String email = request.email().trim().toLowerCase();
		String username = request.username().trim();
		if (userRepository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
			throw new ConflictException("Email is already registered");
		}
		if (userRepository.existsByUsernameIgnoreCaseAndDeletedAtIsNull(username)) {
			throw new ConflictException("Username is already taken");
		}

		ChatUser user = new ChatUser();
		user.setUsername(username);
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setDisplayName(request.displayName());
		return UserResponse.from(userRepository.save(user));
	}

	@Transactional(readOnly = true)
	public AuthTokensResponse login(LoginRequest request) {
		ChatUser user = userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(request.email().trim())
				.orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			throw new BadCredentialsException("Invalid email or password");
		}

		sessionEnforcementService.evictExistingSession(user.getId(), request.deviceType());
		List<String> roles = roles(user);
		String accessToken = jwtService.createAccessToken(user.getId(), request.deviceType(), roles);
		String refreshToken = refreshTokenService.issue(user.getId(), request.deviceType());
		return AuthTokensResponse.bearer(accessToken, refreshToken, jwtService.accessTokenExpiresInSeconds(), request.deviceType(), roles);
	}

	@Transactional(readOnly = true)
	public AuthTokensResponse refresh(RefreshRequest request) {
		RefreshTokenRecord rotated = refreshTokenService.rotate(request.refreshToken());
		ChatUser user = userRepository.findByIdAndDeletedAtIsNull(rotated.userId()).orElse(null);
		if (user == null) {
			refreshTokenService.revoke(rotated.userId(), rotated.deviceType());
			throw new InvalidTokenException("Invalid refresh token");
		}
		List<String> roles = roles(user);
		String accessToken = jwtService.createAccessToken(rotated.userId(), rotated.deviceType(), roles);
		return AuthTokensResponse.bearer(accessToken, rotated.token(), jwtService.accessTokenExpiresInSeconds(), rotated.deviceType(), roles);
	}

	public void logout(ChatPrincipal principal) {
		refreshTokenService.revoke(principal.userId(), principal.deviceType());
	}

	@Transactional
	public void updateFcmToken(ChatPrincipal principal, String token) {
		ChatUser user = userRepository.findByIdAndDeletedAtIsNull(principal.userId())
				.orElseThrow(() -> new InvalidTokenException("Invalid access token"));
		if (principal.deviceType() == DeviceType.MOBILE) {
			user.setFcmTokenMobile(token);
		}
		else {
			user.setFcmTokenWeb(token);
		}
	}

	private List<String> roles(ChatUser user) {
		return List.of("ROLE_" + user.getRole().name());
	}
}
