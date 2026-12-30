package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.identity.application.port.in.AuthenticateUseCase;
import io.github.arthursouto.claraapi.identity.application.port.in.LogoutUseCase;
import io.github.arthursouto.claraapi.identity.application.port.in.RefreshSessionUseCase;
import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.identity.application.port.out.TokenIssuer;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.identity.domain.exceptions.InvalidCredentialsException;
import io.github.arthursouto.claraapi.identity.domain.exceptions.InvalidRefreshTokenException;
import io.github.arthursouto.claraapi.identity.domain.model.RefreshToken;
import io.github.arthursouto.claraapi.identity.domain.model.Session;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Sign-in, renewal and sign-out. The refresh token is random and works once: each renewal returns a new one.
 * If a used one shows up again, two parties hold the same token, so the whole session ends.
 */
public class SessionService implements AuthenticateUseCase, RefreshSessionUseCase, LogoutUseCase {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final TokenIssuer tokens;
    private final RefreshTokenStore refreshTokens;
    private final TransactionRunner transaction;
    private final Duration sessionLifetime;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();
    private final String unknownUserHash;

    public SessionService(
            UserRepository users,
            PasswordHasher hasher,
            TokenIssuer tokens,
            RefreshTokenStore refreshTokens,
            TransactionRunner transaction,
            Duration sessionLifetime,
            Clock clock) {
        this.users = users;
        this.hasher = hasher;
        this.tokens = tokens;
        this.refreshTokens = refreshTokens;
        this.transaction = transaction;
        this.sessionLifetime = sessionLifetime;
        this.clock = clock;
        this.unknownUserHash = hasher.hash(UUID.randomUUID().toString());
    }

    @Override
    public Session authenticate(String email, String password) {
        Optional<User> user = users.findByEmail(email.strip().toLowerCase(Locale.ROOT));
        // The password is checked even without a user, so the response time does not reveal who exists.
        boolean matches = hasher.matches(password, user.map(User::passwordHash).orElse(unknownUserHash));
        User found = user.filter(candidate -> matches && candidate.active())
                .orElseThrow(InvalidCredentialsException::new);
        Instant now = clock.instant();
        refreshTokens.deleteExpired(found.id(), now);
        return open(found, UUID.randomUUID(), now.plus(sessionLifetime));
    }

    @Override
    public Session refresh(String refreshToken) {
        // Thrown outside the transaction, so that revoking a stolen session is not rolled back.
        return transaction.execute(() -> rotate(refreshToken))
                .orElseThrow(InvalidRefreshTokenException::new);
    }

    private Optional<Session> rotate(String refreshToken) {
        Instant now = clock.instant();
        Optional<RefreshToken> found = refreshTokens.findByHash(sha256(refreshToken));
        if (found.isEmpty()) {
            return Optional.empty();
        }
        RefreshToken token = found.get();
        if (token.revoked() || !token.expiresAt().isAfter(now)) {
            return Optional.empty();
        }
        // markUsed also fails when two renewals arrive at the same time.
        if (token.used() || !refreshTokens.markUsed(token.id(), now)) {
            refreshTokens.revoke(token.session(), now);
            return Optional.empty();
        }
        // The expiry stays the same: renewing does not make a session last forever.
        return users.findById(token.userId()).filter(User::active).map(user -> open(user, token.session(), token.expiresAt()));
    }

    @Override
    public void logout(String refreshToken) {
        refreshTokens.findByHash(sha256(refreshToken))
                .ifPresent(token -> refreshTokens.revoke(token.session(), clock.instant()));
    }

    private Session open(User user, UUID session, Instant expiresAt) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshTokens.add(user.id(), session, sha256(refreshToken), expiresAt);
        return new Session(tokens.issue(user), refreshToken, Duration.between(clock.instant(), expiresAt));
    }

    // A fast hash is enough: the token has 256 random bits, so it cannot be guessed like a password.
    static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
