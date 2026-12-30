package io.github.arthursouto.claraapi.identity.infrastructure.config;

import io.github.arthursouto.claraapi.identity.application.port.in.CreateFirstUserUseCase;
import io.github.arthursouto.claraapi.identity.application.port.in.ProfileUseCase;
import io.github.arthursouto.claraapi.identity.application.usecase.ProfileService;
import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.identity.application.port.out.TokenIssuer;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.identity.application.usecase.SessionService;
import io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.persistence.JdbcRefreshTokenStore;
import io.github.arthursouto.claraapi.identity.application.usecase.CreateFirstUserService;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.JwtAuthenticationFilter;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security.LoginRateLimiter;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.persistence.JdbcUserRepository;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.security.BcryptPasswordHasher;
import io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.security.JwtTokenIssuer;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import java.time.Clock;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(AuthProperties.class)
public class SecurityConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http, JwtDecoder decoder, @Value("${springdoc.api-docs.enabled:true}") boolean docs)
            throws Exception {
        return http
                // No cookie and no session: there is nothing for a forged cross-site request to use.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> {
                    // The refresh token in the body is the credential of the last two.
                    requests.requestMatchers(HttpMethod.POST, "/auth/login", "/auth/refresh", "/auth/logout")
                            .permitAll();
                    // Telegram authenticates with its own secret header, checked by the controller.
                    requests.requestMatchers(HttpMethod.POST, "/telegram/webhook").permitAll();
                    // Meta signs the body, and the check of the address carries a token; the controller checks both.
                    requests.requestMatchers(HttpMethod.GET, "/whatsapp/webhook").permitAll();
                    requests.requestMatchers(HttpMethod.POST, "/whatsapp/webhook").permitAll();
                    requests.requestMatchers(HttpMethod.GET,
                            "/.well-known/jwks.json", "/api/features", "/actuator/health").permitAll();
                    // The connection sends the token as its first message; a browser cannot set the header here.
                    requests.requestMatchers(HttpMethod.GET, "/ws/events").permitAll();
                    requests.requestMatchers("/error").permitAll();
                    if (docs) {
                        requests.requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                    }
                    // Anything new is protected unless listed above.
                    requests.anyRequest().authenticated();
                })
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
                    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                    response.getWriter().write(
                            "{\"title\":\"Unauthorized\",\"status\":401,\"detail\":\"Sign in to continue\"}");
                }))
                .addFilterBefore(new JwtAuthenticationFilter(decoder), UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    RSAKey signingKey(AuthProperties properties) {
        if (properties.privateKey() != null) {
            return RsaKeys.load(properties.privateKey());
        }
        if (!properties.allowTemporaryKey()) {
            throw new IllegalStateException("CLARA_JWT_PRIVATE_KEY must be set");
        }
        LOGGER.warn("Using a temporary signing key: the tokens stop working when the application restarts");
        return RsaKeys.temporary();
    }

    @Bean
    JwtEncoder jwtEncoder(RSAKey key) {
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
    }

    @Bean
    JwtDecoder jwtDecoder(RSAKey key, AuthProperties properties) throws JOSEException {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        // Besides the signature: expiry, who issued it and for whom.
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(properties.issuer()),
                new JwtClaimValidator<List<String>>(
                        JwtClaimNames.AUD, audience -> audience != null && audience.contains(properties.audience()))));
        return decoder;
    }

    @Bean
    LoginRateLimiter loginRateLimiter() {
        return new LoginRateLimiter(Clock.systemUTC());
    }

    @Bean
    UserRepository userRepository(JdbcClient jdbc) {
        return new JdbcUserRepository(jdbc);
    }

    @Bean
    PasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    TokenIssuer tokenIssuer(JwtEncoder encoder, AuthProperties properties) {
        return new JwtTokenIssuer(encoder, properties.issuer(), properties.audience(),
                properties.tokenLifetime(), Clock.systemUTC());
    }

    @Bean
    RefreshTokenStore refreshTokenStore(JdbcClient jdbc) {
        return new JdbcRefreshTokenStore(jdbc);
    }

    /** One service for sign-in, renewal and sign-out. */
    @Bean
    SessionService sessionService(
            UserRepository users,
            PasswordHasher hasher,
            TokenIssuer tokens,
            RefreshTokenStore refreshTokens,
            TransactionRunner transaction,
            AuthProperties properties) {
        return new SessionService(users, hasher, tokens, refreshTokens, transaction,
                properties.sessionLifetime(), Clock.systemUTC());
    }

    @Bean
    ProfileUseCase profileUseCase(UserRepository users, PasswordHasher hasher, PhotoStorage photos,
            RefreshTokenStore refreshTokens, TransactionRunner transaction) {
        return new ProfileService(users, hasher, photos, refreshTokens, transaction, Clock.systemUTC());
    }

    @Bean
    CreateFirstUserUseCase createFirstUserUseCase(UserRepository users, PasswordHasher hasher) {
        return new CreateFirstUserService(users, hasher);
    }

    @Bean
    ApplicationRunner firstUser(CreateFirstUserUseCase createFirstUser, AuthProperties properties) {
        return arguments -> {
            String email = properties.adminEmail();
            String password = properties.adminPassword();
            if (email != null && !email.isBlank() && password != null && !password.isBlank()
                    && createFirstUser.createIfNone(properties.adminName(), email, password)) {
                LOGGER.info("First user created");
            }
        };
    }
}
