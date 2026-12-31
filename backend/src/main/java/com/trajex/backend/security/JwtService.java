package com.trajex.backend.security;

import java.time.Instant;
import java.util.UUID;

import com.trajex.backend.user.User;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    // ==================================================
    // 1. Dependencies and configuration
    // ==================================================

    private final JwtEncoder jwtEncoder;

    private final String issuer;

    private final long expirationSeconds;

    // ==================================================
    // 2. Constructor
    // ==================================================

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${jwt.issuer}") String issuer,
            @Value("${jwt.expiration}") long expirationSeconds) {

        if (issuer == null || issuer.isBlank()) {

            throw new IllegalArgumentException(
                    "JWT issuer must not be blank"
            );
        }

        if (expirationSeconds <= 0) {

            throw new IllegalArgumentException(
                    "JWT expiration must be greater than zero"
            );
        }

        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
    }

    // ==================================================
    // 3. Generate JWT access token
    // ==================================================

    public String generateToken(User user) {

        if (user == null || user.getId() == null) {

            throw new IllegalArgumentException(
                    "A persisted user is required"
            );
        }

        if (!user.isActive()) {

            throw new IllegalStateException(
                    "Cannot generate a token for an inactive account"
            );
        }

        Instant now = Instant.now();

        // Build JWT claims

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer(issuer)

                .subject(user.getId().toString())

                .issuedAt(now)

                .expiresAt(
                        now.plusSeconds(expirationSeconds)
                )

                .id(UUID.randomUUID().toString())

                .claim("email", user.getEmail())

                .claim("role", user.getRole().name())

                .claim(
                        "tokenVersion",
                        user.getTokenVersion()
                )

                .build();

        // Configure HS256 signing algorithm

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        // Encode and sign JWT

        return jwtEncoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }

    // ==================================================
    // 4. Retrieve expiration duration
    // ==================================================

    public long getExpirationSeconds() {

        return expirationSeconds;
    }
}