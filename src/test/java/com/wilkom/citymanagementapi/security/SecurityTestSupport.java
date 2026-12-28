package com.wilkom.citymanagementapi.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import org.springframework.test.context.DynamicPropertyRegistry;

public final class SecurityTestSupport {

	public static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	static final String ISSUER = "https://issuer.example.test";
	static final String AUDIENCE = "city-management-api";
	static final KeyPair SIGNING_KEY = generateKeyPair();

	private SecurityTestSupport() {
	}

	public static void registerJwtProperties(DynamicPropertyRegistry registry) {
		registerJwtProperties(registry, ISSUER);
	}

	public static void registerJwtProperties(DynamicPropertyRegistry registry, String issuer) {
		registry.add("security.jwt.public-key", () -> publicKeyPem(SIGNING_KEY));
		registry.add("security.jwt.issuer", () -> issuer);
		registry.add("security.jwt.audience", () -> AUDIENCE);
	}

	public static String token(Instant expiresAt, Map<String, Object> additionalClaims) {
		return token(ISSUER, expiresAt, additionalClaims);
	}

	public static String token(String issuer, Instant expiresAt,
			Map<String, Object> additionalClaims) {
		return sign(SIGNING_KEY.getPrivate(), issuer, expiresAt, additionalClaims, true);
	}

	static String token(KeyPair keyPair, Instant expiresAt, Map<String, Object> additionalClaims) {
		return sign(keyPair.getPrivate(), ISSUER, expiresAt, additionalClaims, true);
	}

	static String tokenWithoutAudience(Instant expiresAt, Map<String, Object> additionalClaims) {
		return sign(SIGNING_KEY.getPrivate(), ISSUER, expiresAt, additionalClaims, false);
	}

	static String publicKeyPem(KeyPair keyPair) {
		String encoded = Base64.getMimeEncoder(64, new byte[] { '\n' })
				.encodeToString(keyPair.getPublic().getEncoded());
		return "-----BEGIN PUBLIC KEY-----\n" + encoded + "\n-----END PUBLIC KEY-----";
	}

	static KeyPair generateKeyPair() {
		try {
			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		} catch (Exception exception) {
			throw new IllegalStateException("Could not generate an ephemeral test key pair", exception);
		}
	}

	private static String sign(java.security.PrivateKey privateKey, String issuer, Instant expiresAt,
			Map<String, Object> additionalClaims, boolean includeAudience) {
		try {
			Instant issuedAt = expiresAt != null && !expiresAt.isAfter(NOW)
					? expiresAt.minusSeconds(1)
					: NOW;
			JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
					.issuer(issuer)
					.issueTime(java.util.Date.from(issuedAt));
			if (includeAudience) {
				claims.audience(AUDIENCE);
			}
			if (expiresAt != null) {
				claims.expirationTime(java.util.Date.from(expiresAt));
			}
			additionalClaims.forEach(claims::claim);
			SignedJWT signedJwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims.build());
			signedJwt.sign(new RSASSASigner(privateKey));
			return signedJwt.serialize();
		} catch (Exception exception) {
			throw new IllegalStateException("Could not sign an ephemeral test token", exception);
		}
	}
}
