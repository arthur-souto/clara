package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.controller;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.TokenIssuer;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.security.JwtTokenIssuer;
import io.github.arthursouto.claraapi.identity.infrastructure.config.SecurityConfig;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {AuthController.class, ProfileController.class},
        properties = {"telegram.bot-token=t", "telegram.webhook-secret=s", "clara.auth.allow-temporary-key=true"})
@Import(SecurityConfig.class)
@EnableConfigurationProperties(TelegramProperties.class)
class SecurityTest {

    private static final UUID ANA_ID = UUID.fromString("0b7c2f4e-9a51-4d0e-8a3f-2f6f1c9d7a11");

    private static final User ANA = new User(ANA_ID, "Ana", "ana@exemplo.com", "hash");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TokenIssuer tokens;

    @Autowired
    private JwtEncoder encoder;

    @MockitoBean
    private UserRepository users;

    @MockitoBean
    private PasswordHasher hasher;

    @MockitoBean
    private io.github.arthursouto.claraapi.identity.application.port.out.PhotoStorage photos;

    @MockitoBean
    private io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore refreshTokens;

    @MockitoBean
    private io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner transaction;

    @Test
    void treatsATokenWithTheOldNumericIdAsNoToken() throws Exception {
        var now = java.time.Instant.now();
        var claims = org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
                .issuer("clara-api")
                .audience(java.util.List.of("clara"))
                .subject("7")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(60))
                .build();
        String old = encoder.encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters.from(
                        org.springframework.security.oauth2.jwt.JwsHeader
                                .with(org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256)
                                .build(),
                        claims))
                .getTokenValue();

        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + old)).andExpect(status().isUnauthorized());
    }

    @Test
    void signsInAndRecognisesTheUser() throws Exception {
        when(users.findByEmail("ana@exemplo.com")).thenReturn(Optional.of(ANA));
        when(hasher.matches("segredo", "hash")).thenReturn(true);

        mockMvc.perform(login("Ana@Exemplo.com", "segredo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty());
        when(users.findById(ANA_ID)).thenReturn(Optional.of(ANA));
        mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + tokens.issue(ANA).value()))
                .andExpect(jsonPath("$.id").value(ANA_ID.toString()))
                .andExpect(jsonPath("$.email").value("ana@exemplo.com"));
    }

    @Test
    void refusesAWrongPasswordAndAnUnknownUserTheSameWay() throws Exception {
        when(users.findByEmail("ana@exemplo.com")).thenReturn(Optional.of(ANA));

        mockMvc.perform(login("ana@exemplo.com", "errada")).andExpect(status().isUnauthorized());
        mockMvc.perform(login("ninguem@exemplo.com", "errada")).andExpect(status().isUnauthorized());
    }

    @Test
    void protectsEverythingThatIsNotListedAsPublic() throws Exception {
        for (String path : new String[] {"/api/me", "/api/appointments", "/reports/appointments.xlsx",
                "/dev/installations/1/invite", "/qualquer"}) {
            mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        // These two need no access token, which is expired or gone when they are called.
        mockMvc.perform(post("/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"x\"}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/auth/refresh").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        // Not loaded in this test, so 404: what matters is that it does not ask for a token.
        mockMvc.perform(post("/telegram/webhook")).andExpect(status().isNotFound());
        mockMvc.perform(get("/.well-known/jwks.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys[0].n").isNotEmpty())
                .andExpect(jsonPath("$.keys[0].d").doesNotExist());
    }

    @Test
    void refusesATamperedExpiredOrForeignToken() throws Exception {
        String valid = tokens.issue(ANA).value();
        int signature = valid.lastIndexOf('.') + 1;
        String tampered = valid.substring(0, signature)
                + (valid.charAt(signature) == 'A' ? 'B' : 'A') + valid.substring(signature + 1);
        String expired = issuer(encoder, "clara-api", "clara", Duration.ofHours(-2));
        String otherAudience = issuer(encoder, "clara-api", "outro", Duration.ofHours(1));
        String otherIssuer = issuer(encoder, "outro", "clara", Duration.ofHours(1));
        RSAKey otherKey = new RSAKeyGenerator(2048).generate();
        String foreign = issuer(new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(otherKey))),
                "clara-api", "clara", Duration.ofHours(1));

        for (String token : new String[] {tampered, expired, otherAudience, otherIssuer, foreign, "lixo"}) {
            mockMvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                    .andExpect(status().isUnauthorized());
        }
    }

    // An expired token needs its dates in the past, so the clock is moved back instead of using a negative lifetime.
    private static String issuer(JwtEncoder encoder, String issuer, String audience, Duration validFor) {
        Clock clock = Clock.offset(Clock.systemUTC(), validFor.minus(Duration.ofHours(1)));
        return new JwtTokenIssuer(encoder, issuer, audience, Duration.ofHours(1), clock).issue(ANA).value();
    }

    private static org.springframework.test.web.servlet.RequestBuilder login(String email, String password) {
        return post("/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }
}
