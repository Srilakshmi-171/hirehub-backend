package com.hirehub.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.hirehub.entity.User;

import io.jsonwebtoken.Jwts;

class JwtServiceTest {

    private JwtService jwtService;

    private byte[] secretBytes;

    @BeforeEach
    void setUp() {
        secretBytes = new byte[32];

        // Test-only key; never use this in production.
        for (int i = 0; i < secretBytes.length; i++) {
            secretBytes[i] = (byte) (i + 1);
        }

        String testSecret = Base64.getEncoder()
                .encodeToString(secretBytes);

        jwtService = new JwtService(testSecret);
    }

    @Test
    void generateTokenShouldContainCorrectUserId() {
        // Arrange
        User user = new User();
        user.setId(101L);
        user.setEmail("candidate@example.com");

        // Act
        String token = jwtService.generateToken(user);
        Long extractedUserId = jwtService.extractUserId(token);

        // Assert
        assertEquals(101L, extractedUserId);
    }

    @Test
    void expiredTokenShouldBeRejected() {
        // Arrange: Create a token that expired one minute ago
        String token = Jwts.builder()
                .subject("101")
                .issuedAt(new java.util.Date(
                        System.currentTimeMillis() - 120_000))
                .expiration(new java.util.Date(
                        System.currentTimeMillis() - 60_000))
                .signWith(
                        io.jsonwebtoken.security.Keys.hmacShaKeyFor(secretBytes),
                        io.jsonwebtoken.SignatureAlgorithm.HS256)
                .compact();

        // Act and Assert: An expired token must be rejected
        assertThrows(
                io.jsonwebtoken.ExpiredJwtException.class,
                () -> jwtService.extractUserId(token));
    }


	@Test
	void tokenSignedWithDifferentSecretShouldBeRejected() {

	    // Create a different signing key.
	    byte[] differentSecretBytes = new byte[32];

	    for (int i = 0; i < differentSecretBytes.length; i++) {
	        differentSecretBytes[i] = (byte) 99;
	    }

	    // Generate a token using the different key.
	    String token = Jwts.builder()
	            .subject("101")
	            .signWith(
	                    io.jsonwebtoken.security.Keys.hmacShaKeyFor(
	                            differentSecretBytes))
	            .compact();

	    // The original JwtService must reject this token.
	    assertThrows(
	            io.jsonwebtoken.security.SignatureException.class,
	            () -> jwtService.extractUserId(token));
	}


	@Test
	void malformedTokenShouldBeRejected() {

	    assertThrows(
	            io.jsonwebtoken.JwtException.class,
	            () -> jwtService.extractUserId("this-is-not-a-valid-jwt"));
	}


	@Test
	void blankSecretShouldBeRejected() {

	    assertThrows(
	            IllegalStateException.class,
	            () -> new JwtService("   "));
	}


}
