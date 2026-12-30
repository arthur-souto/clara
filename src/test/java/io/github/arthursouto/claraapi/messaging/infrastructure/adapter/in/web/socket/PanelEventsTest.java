package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.socket;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PanelEventsTest {

    private final JwtDecoder decoder = mock(JwtDecoder.class);
    private final PanelEvents events = new PanelEvents(decoder);
    private final WebSocketSession session = mock(WebSocketSession.class);

    @AfterEach
    void stop() {
        events.destroy();
    }

    @Test
    void tellsOnlyWhoSignedIn() throws Exception {
        when(session.getId()).thenReturn("1");
        when(decoder.decode("good")).thenReturn(Jwt.withTokenValue("good").header("alg", "RS256")
                .subject("x").expiresAt(Instant.now().plusSeconds(60)).build());
        events.afterConnectionEstablished(session);

        events.changed();
        events.flush();
        verify(session, never()).sendMessage(any());

        events.handleTextMessage(session, new TextMessage("good"));
        events.changed();
        events.changed();
        events.flush();

        verify(session).sendMessage(new TextMessage("ready"));
        verify(session).sendMessage(new TextMessage("changed"));
    }

    @Test
    void closesAConnectionWithABadToken() throws Exception {
        when(session.getId()).thenReturn("1");
        when(decoder.decode("bad")).thenThrow(new BadJwtException("no"));

        events.handleTextMessage(session, new TextMessage("bad"));

        verify(session).close(PanelEvents.UNAUTHORIZED);
        verify(session, never()).sendMessage(any());
    }
}
