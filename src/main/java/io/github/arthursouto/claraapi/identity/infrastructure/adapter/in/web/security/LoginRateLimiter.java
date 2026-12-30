package io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.security;

import io.github.arthursouto.claraapi.identity.infrastructure.adapter.in.web.exceptions.TooManyAttemptsException;
import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Slows down password guessing. Every attempt counts as it starts, so parallel requests cannot slip through,
 * and a successful one is given back. Counts are kept in memory: they are per instance and reset on restart.
 */
public class LoginRateLimiter {

    static final Duration WINDOW = Duration.ofMinutes(15);
    /** The same address trying the same account. */
    static final int PER_ADDRESS_AND_ACCOUNT = 5;
    /** One address trying several accounts. */
    static final int PER_ADDRESS = 20;
    /** Many addresses trying one account. High, so that a stranger cannot easily lock someone out. */
    static final int PER_ACCOUNT = 50;
    private static final int MAX_KEYS = 10_000;

    private record Count(int attempts, Instant resetsAt) {
    }

    private record Limit(String key, int attempts) {
    }

    private final Clock clock;
    private final Map<String, Count> counts = new HashMap<>();

    public LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    /** Counts an attempt, or refuses it if any limit was reached. */
    public synchronized void attempt(String address, String email) {
        Instant now = clock.instant();
        counts.values().removeIf(count -> !count.resetsAt().isAfter(now));
        List<Limit> limits = limits(address, email);
        for (Limit limit : limits) {
            Count count = counts.get(limit.key());
            if (count != null && count.attempts() >= limit.attempts()) {
                throw new TooManyAttemptsException(Duration.between(now, count.resetsAt()));
            }
        }
        if (counts.size() >= MAX_KEYS) {
            throw new TooManyAttemptsException(WINDOW);
        }
        for (Limit limit : limits) {
            counts.merge(limit.key(), new Count(1, now.plus(WINDOW)),
                    (old, one) -> new Count(old.attempts() + 1, old.resetsAt()));
        }
    }

    public synchronized void succeeded(String address, String email) {
        List<Limit> limits = limits(address, email);
        counts.remove(limits.getFirst().key());
        limits.stream().skip(1).forEach(limit -> counts.computeIfPresent(limit.key(),
                (key, count) -> new Count(count.attempts() - 1, count.resetsAt())));
    }

    private static List<Limit> limits(String address, String email) {
        String account = email.strip().toLowerCase(Locale.ROOT);
        return List.of(
                new Limit("both:" + address + " " + account, PER_ADDRESS_AND_ACCOUNT),
                new Limit("address:" + address, PER_ADDRESS),
                new Limit("account:" + account, PER_ACCOUNT));
    }

    /**
     * The caller's address. A local proxy or tunnel reports the real one in {@code X-Forwarded-For}; only then
     * is the header read, from the right, because whatever the caller sends ends up on the left.
     */
    public static String addressOf(HttpServletRequest request) {
        String peer = request.getRemoteAddr();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded == null || !isLocal(peer)) {
            return peer;
        }
        String[] addresses = forwarded.split(",");
        for (int i = addresses.length - 1; i >= 0; i--) {
            String address = addresses[i].strip();
            if (!address.isEmpty() && !isLocal(address)) {
                return address;
            }
        }
        return peer;
    }

    private static boolean isLocal(String address) {
        // Only literal addresses are parsed, so that a header can never cause a name lookup.
        if (!address.matches("[0-9.]+|[0-9a-fA-F:.]*:[0-9a-fA-F:.]*")) {
            return false;
        }
        try {
            return InetAddress.getByName(address).isLoopbackAddress();
        } catch (UnknownHostException exception) {
            return false;
        }
    }
}
