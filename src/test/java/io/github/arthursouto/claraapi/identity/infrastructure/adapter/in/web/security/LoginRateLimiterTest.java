package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security;

import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.exceptions.TooManyAttemptsException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginRateLimiterTest {

    private final LoginRateLimiter limiter =
            new LoginRateLimiter(Clock.fixed(Instant.parse("2027-01-01T00:00:00Z"), ZoneOffset.UTC));

    @Test
    void blocksAnAddressAfterFiveFailuresOnOneAccountButNotOtherAddresses() {
        fail("1.1.1.1", "ana@exemplo.com", 5);

        assertBlocked("1.1.1.1", "ANA@exemplo.com ");
        assertThatCode(() -> limiter.attempt("2.2.2.2", "ana@exemplo.com")).doesNotThrowAnyException();
    }

    @Test
    void blocksAnAddressThatTriesManyAccounts() {
        for (int i = 0; i < LoginRateLimiter.PER_ADDRESS; i++) {
            limiter.attempt("1.1.1.1", i + "@exemplo.com");
        }

        assertBlocked("1.1.1.1", "outro@exemplo.com");
    }

    @Test
    void blocksAnAccountAttackedFromManyAddresses() {
        for (int i = 0; i < LoginRateLimiter.PER_ACCOUNT; i++) {
            limiter.attempt("10.0.0." + i, "ana@exemplo.com");
        }

        assertBlocked("2.2.2.2", "ana@exemplo.com");
    }

    @Test
    void successfulSignInsDoNotAddUp() {
        for (int i = 0; i < 100; i++) {
            limiter.attempt("1.1.1.1", "ana@exemplo.com");
            limiter.succeeded("1.1.1.1", "ana@exemplo.com");
        }

        assertThatCode(() -> limiter.attempt("1.1.1.1", "ana@exemplo.com")).doesNotThrowAnyException();
    }

    @Test
    void readsTheForwardedAddressOnlyFromALocalProxyAndFromTheRight() {
        assertThat(address("127.0.0.1", "9.9.9.9, 203.0.113.5, ::1")).isEqualTo("203.0.113.5");
        assertThat(address("198.51.100.1", "203.0.113.5")).isEqualTo("198.51.100.1");
        assertThat(address("127.0.0.1", null)).isEqualTo("127.0.0.1");
    }

    private static String address(String peer, String forwarded) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(peer);
        if (forwarded != null) {
            request.addHeader("X-Forwarded-For", forwarded);
        }
        return LoginRateLimiter.addressOf(request);
    }

    private void fail(String address, String email, int times) {
        for (int i = 0; i < times; i++) {
            limiter.attempt(address, email);
        }
    }

    private void assertBlocked(String address, String email) {
        assertThatThrownBy(() -> limiter.attempt(address, email)).isInstanceOf(TooManyAttemptsException.class);
    }
}
