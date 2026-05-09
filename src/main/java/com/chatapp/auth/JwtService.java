package com.chatapp.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

	private static final Logger log = LoggerFactory.getLogger(JwtService.class);

	private final JwtProperties properties;
	private final Clock clock;
	private PrivateKey privateKey;
	private PublicKey publicKey;

	@Autowired
	public JwtService(JwtProperties properties) {
		this(properties, Clock.systemUTC());
	}

	JwtService(JwtProperties properties, Clock clock) {
		this.properties = properties;
		this.clock = clock;
	}

	@PostConstruct
	void loadKeys() {
		try {
			Path privateKeyPath = Path.of(properties.privateKeyPath());
			Path publicKeyPath = Path.of(properties.publicKeyPath());
			if (Files.exists(privateKeyPath) && Files.exists(publicKeyPath)) {
				privateKey = readPrivateKey(privateKeyPath);
				publicKey = readPublicKey(publicKeyPath);
				return;
			}

			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			KeyPair keyPair = generator.generateKeyPair();
			privateKey = keyPair.getPrivate();
			publicKey = keyPair.getPublic();
			log.warn("JWT key files were not found. Generated an ephemeral RSA key pair for local development.");
		}
		catch (Exception ex) {
			throw new IllegalStateException("Unable to initialize JWT keys", ex);
		}
	}

	public String createAccessToken(UUID userId, DeviceType deviceType) {
		return createAccessToken(userId, deviceType, List.of("ROLE_USER"));
	}

	public String createAccessToken(UUID userId, DeviceType deviceType, List<String> roles) {
		Instant now = clock.instant();
		Instant expiresAt = now.plus(properties.accessTokenTtl());
		return Jwts.builder()
				.subject(userId.toString())
				.claim("deviceType", deviceType.name())
				.claim("roles", normalizeRoles(roles))
				.issuedAt(Date.from(now))
				.expiration(Date.from(expiresAt))
				.signWith(privateKey, Jwts.SIG.RS256)
				.compact();
	}

	public ChatPrincipal parseAccessToken(String token) {
		try {
			Claims claims = Jwts.parser()
					.verifyWith(publicKey)
					.build()
					.parseSignedClaims(token)
					.getPayload();
			UUID userId = UUID.fromString(claims.getSubject());
			DeviceType deviceType = DeviceType.valueOf(claims.get("deviceType", String.class));
			return new ChatPrincipal(userId, deviceType, normalizeRoles(claims.get("roles", List.class)));
		}
		catch (IllegalArgumentException | JwtException ex) {
			throw new InvalidTokenException("Invalid access token", ex);
		}
	}

	public long accessTokenExpiresInSeconds() {
		return properties.accessTokenTtl().toSeconds();
	}

	private PrivateKey readPrivateKey(Path path) throws Exception {
		byte[] encoded = decodePem(path, "PRIVATE KEY");
		return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(encoded));
	}

	private PublicKey readPublicKey(Path path) throws Exception {
		byte[] encoded = decodePem(path, "PUBLIC KEY");
		return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(encoded));
	}

	private byte[] decodePem(Path path, String type) throws IOException {
		String pem = Files.readString(path)
				.replace("-----BEGIN " + type + "-----", "")
				.replace("-----END " + type + "-----", "")
				.replaceAll("\\s", "");
		return Base64.getDecoder().decode(pem);
	}

	private List<String> normalizeRoles(List<?> roles) {
		if (roles == null || roles.isEmpty()) {
			return List.of("ROLE_USER");
		}
		List<String> normalized = new ArrayList<>();
		for (Object role : roles) {
			if (role == null) {
				continue;
			}
			String value = role.toString().trim();
			if (value.isEmpty()) {
				continue;
			}
			normalized.add(value.startsWith("ROLE_") ? value : "ROLE_" + value);
		}
		return normalized.isEmpty() ? List.of("ROLE_USER") : List.copyOf(normalized);
	}
}
