package io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.security;

import io.github.arthursouto.claraapi.identity.application.port.out.TokenIssuer;
import io.github.arthursouto.claraapi.identity.domain.model.AccessToken;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Signs the token with the private key; whoever has the public key can check it. */
public class JwtTokenIssuer implements TokenIssuer {

    private final JwtEncoder encoder;
    private final String issuer;
    private final String audience;
    private final Duration lifetime;
    private final Clock clock;

    public JwtTokenIssuer(JwtEncoder encoder, String issuer, String audience, Duration lifetime, Clock clock) {
        this.encoder = encoder;
        this.issuer = issuer;
        this.audience = audience;
        this.lifetime = lifetime;
        this.clock = clock;
    }

    @Override
    public AccessToken issue(User user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .audience(List.of(audience))
                .subject(String.valueOf(user.id()))
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .id(UUID.randomUUID().toString())
                .claim("name", user.name())
                .claim("email", user.email())
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        return new AccessToken(
                encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), lifetime);
    }
}
