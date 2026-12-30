package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.identity.domain.exceptions.InvalidRefreshTokenException;
import io.github.arthursouto.claraapi.identity.domain.model.AccessToken;
import io.github.arthursouto.claraapi.identity.domain.model.RefreshToken;
import io.github.arthursouto.claraapi.identity.domain.model.Session;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SessionServiceTest {

    private static final UUID ANA_ID = UUID.fromString("0b7c2f4e-9a51-4d0e-8a3f-2f6f1c9d7a11");

    private static final User ANA = new User(ANA_ID, "Ana", "ana@exemplo.com", "senha");

    private final MovingClock clock = new MovingClock();
    private final MemoryStore store = new MemoryStore();
    private final SessionService service = new SessionService(
            users(), hasher(), user -> new AccessToken("jwt", Duration.ofMinutes(15)), store,
            directTransaction(), Duration.ofDays(30), clock);

    @Test
    void storesOnlyTheHashOfTheRefreshToken() {
        String token = login().refreshToken();

        assertThat(store.hashes).containsExactly(SessionService.sha256(token)).doesNotContain(token);
    }

    @Test
    void renewingGivesAnotherTokenAndKeepsTheExpiry() {
        String first = login().refreshToken();
        clock.pass(Duration.ofDays(10));

        Session renewed = service.refresh(first);

        assertThat(renewed.refreshToken()).isNotEqualTo(first);
        assertThat(renewed.refreshExpiresIn()).isEqualTo(Duration.ofDays(20));
    }

    @Test
    void usingATokenTwiceEndsTheWholeSessionButNotTheOthers() {
        String first = login().refreshToken();
        String otherDevice = login().refreshToken();
        String second = service.refresh(first).refreshToken();

        assertRefused(first);
        assertRefused(second);
        assertThat(service.refresh(otherDevice)).isNotNull();
    }

    @Test
    void refusesAnExpiredOrUnknownToken() {
        String token = login().refreshToken();
        clock.pass(Duration.ofDays(30));

        assertRefused(token);
        assertRefused("inventado");
    }

    @Test
    void signingOutEndsTheSession() {
        String token = login().refreshToken();

        service.logout(token);
        service.logout("inventado");

        assertRefused(token);
    }

    private Session login() {
        return service.authenticate("ana@exemplo.com", "senha");
    }

    private void assertRefused(String token) {
        assertThatThrownBy(() -> service.refresh(token)).isInstanceOf(InvalidRefreshTokenException.class);
    }

    private static UserRepository users() {
        return new UserRepository() {
        @Override
        public void updatePassword(UUID id, String passwordHash) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void update(UUID id, String name, String email) {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.util.Optional<io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto> findPhoto(UUID id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void setPhoto(UUID id, io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto photo) {
            throw new UnsupportedOperationException();
        }

            @Override
            public Optional<User> findByEmail(String email) {
                return Optional.of(ANA);
            }

            @Override
            public Optional<User> findById(UUID id) {
                return Optional.of(ANA);
            }

            @Override
            public boolean isEmpty() {
                return false;
            }

            @Override
            public void add(String name, String email, String passwordHash) {
                throw new UnsupportedOperationException();
            }
        };
    }

    private static PasswordHasher hasher() {
        return new PasswordHasher() {
            @Override
            public String hash(String password) {
                return password;
            }

            @Override
            public boolean matches(String password, String hash) {
                return password.equals(hash);
            }
        };
    }

    private static TransactionRunner directTransaction() {
        return new TransactionRunner() {
            @Override
            public <T> T execute(Supplier<T> work) {
                return work.get();
            }
        };
    }

    private static final class MovingClock extends Clock {

        private Instant now = Instant.parse("2027-01-01T00:00:00Z");

        void pass(Duration time) {
            now = now.plus(time);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    private static final class MemoryStore implements RefreshTokenStore {

        private final List<String> hashes = new ArrayList<>();
        private final List<RefreshToken> tokens = new ArrayList<>();

        @Override
        public void add(UUID userId, UUID session, String tokenHash, Instant expiresAt) {
            hashes.add(tokenHash);
            tokens.add(new RefreshToken(tokens.size(), userId, session, expiresAt, false, false));
        }

        @Override
        public Optional<RefreshToken> findByHash(String tokenHash) {
            return hashes.contains(tokenHash)
                    ? Optional.of(tokens.get(hashes.indexOf(tokenHash)))
                    : Optional.empty();
        }

        @Override
        public boolean markUsed(long id, Instant at) {
            RefreshToken token = tokens.get((int) id);
            tokens.set((int) id, new RefreshToken(
                    id, token.userId(), token.session(), token.expiresAt(), true, token.revoked()));
            return !token.used() && !token.revoked();
        }

        @Override
        public void revoke(UUID session, Instant at) {
            tokens.replaceAll(token -> token.session().equals(session)
                    ? new RefreshToken(token.id(), token.userId(), session, token.expiresAt(), token.used(), true)
                    : token);
        }

        @Override
        public void revokeAll(UUID userId, Instant at) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void deleteExpired(UUID userId, Instant now) {
            // Not needed here: expired tokens are refused anyway.
        }
    }
}
