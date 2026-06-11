/*
 * Servicio de firma y validación de tokens JWT HS256 a partir de app.jwt.secret.
 */
package com.sabore.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import com.sabore.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import jakarta.annotation.PostConstruct;

@Service
public class JwtService {

	private final JwtProperties jwtProperties;
	private SecretKey signingKey;

	public JwtService(JwtProperties jwtProperties) {
		this.jwtProperties = jwtProperties;
	}

	@PostConstruct
	void initKey() {
		String secret = jwtProperties.getSecret();
		if (secret == null || secret.isBlank()) {
			throw new IllegalStateException("app.jwt.secret (APP_JWT_SECRET) debe estar definido");
		}
		this.signingKey = hmacSha256KeyFromSecret(secret);
	}

	private static SecretKey hmacSha256KeyFromSecret(String secret) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
			return Keys.hmacShaKeyFor(digest);
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	public String generateToken(String subject) {
		Date expiry = Date.from(Instant.now().plusMillis(jwtProperties.getExpirationMs()));
		return Jwts.builder()
				.subject(subject)
				.expiration(expiry)
				.signWith(signingKey)
				.compact();
	}

	public String extractUsername(String token) {
		return parseClaims(token).getSubject();
	}

	private Claims parseClaims(String token) {
		return Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token).getPayload();
	}

	/**
	 * @return true si la firma y la caducidad son válidas
	 */
	public boolean isValid(String token) {
		try {
			parseClaims(token);
			return true;
		}
		catch (ExpiredJwtException | MalformedJwtException | SignatureException | IllegalArgumentException e) {
			return false;
		}
	}
}
