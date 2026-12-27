package com.stockflow.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

class JwtConfigTest {

    private final JwtConfig config = new JwtConfig("a-test-secret-that-is-long-enough-1234");

    @Test
    void acceptsAValidToken() {
        String token = createToken(config, Instant.now());

        assertThat(config.jwtDecoder().decode(token).getClaimAsString("role")).isEqualTo("STAFF");
    }

    @Test
    void rejectsAnExpiredToken() {
        String token = createToken(config, Instant.now().minusSeconds(7200));

        assertThatThrownBy(() -> config.jwtDecoder().decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsATokenSignedWithAnotherSecret() {
        String token = createToken(new JwtConfig("another-secret-that-is-long-enough-56"), Instant.now());

        assertThatThrownBy(() -> config.jwtDecoder().decode(token)).isInstanceOf(JwtException.class);
    }

    private String createToken(JwtConfig signer, Instant issuedAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject("1")
                .claim("role", "STAFF")
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plusSeconds(1800))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return signer.jwtEncoder().encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
