package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.socket;

import org.springframework.beans.factory.DisposableBean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Tells the open panels that something changed; they read what changed through the API, where access is checked.
 * The first message of a connection is the access token, so that it never goes in an address that gets logged.
 * The connections are kept in memory: with more than one instance this needs a shared channel.
 */
public class PanelEvents extends TextWebSocketHandler implements DisposableBean {

    /** The token was refused or expired: the panel renews it and connects again. */
    static final CloseStatus UNAUTHORIZED = new CloseStatus(4401, "Sign in again");
    private static final Duration TIME_TO_SIGN_IN = Duration.ofSeconds(10);

    private final JwtDecoder decoder;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final AtomicBoolean pending = new AtomicBoolean();
    private final Map<String, WebSocketSession> signedIn = new ConcurrentHashMap<>();
    private final Map<String, ScheduledFuture<?>> deadlines = new ConcurrentHashMap<>();

    public PanelEvents(JwtDecoder decoder) {
        this.decoder = decoder;
        // Many messages in the same second become one notice.
        scheduler.scheduleWithFixedDelay(this::flush, 1, 1, TimeUnit.SECONDS);
    }

    /** Inside a transaction the notice waits for the commit, so that the panel reads what was written. */
    public void changed() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    pending.set(true);
                }
            });
        } else {
            pending.set(true);
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        closeLater(session, TIME_TO_SIGN_IN);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        if (signedIn.containsKey(session.getId())) {
            return;
        }
        try {
            Jwt jwt = decoder.decode(message.getPayload());
            WebSocketSession safe = new ConcurrentWebSocketSessionDecorator(session, 5_000, 16 * 1024);
            signedIn.put(session.getId(), safe);
            closeLater(session, Duration.between(Instant.now(), jwt.getExpiresAt()));
            send(safe, "ready");
        } catch (JwtException exception) {
            close(session, UNAUTHORIZED);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        signedIn.remove(session.getId());
        ScheduledFuture<?> deadline = deadlines.remove(session.getId());
        if (deadline != null) {
            deadline.cancel(false);
        }
    }

    @Override
    public void destroy() {
        scheduler.shutdownNow();
    }

    void flush() {
        if (pending.getAndSet(false)) {
            signedIn.values().forEach(session -> send(session, "changed"));
        }
    }

    private void closeLater(WebSocketSession session, Duration wait) {
        ScheduledFuture<?> previous = deadlines.put(session.getId(), scheduler.schedule(
                () -> close(session, UNAUTHORIZED), Math.max(0, wait.toMillis()), TimeUnit.MILLISECONDS));
        if (previous != null) {
            previous.cancel(false);
        }
    }

    // One broken connection must not stop the notice to the others.
    private static void send(WebSocketSession session, String text) {
        try {
            session.sendMessage(new TextMessage(text));
        } catch (IOException | RuntimeException exception) {
            close(session, CloseStatus.SESSION_NOT_RELIABLE);
        }
    }

    private static void close(WebSocketSession session, CloseStatus status) {
        try {
            session.close(status);
        } catch (IOException exception) {
            // It is already gone.
        }
    }
}
