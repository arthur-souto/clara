package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.image;

import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationSession;
import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PngConversationImageTest {

    private static final Instant AT = Instant.parse("2026-12-28T12:00:00Z");

    @Test
    void drawsTheConversationTallerAsItGrows() throws IOException {
        var renderer = new PngConversationImage("Acme", Clock.fixed(AT, ZoneOffset.UTC));
        var session = new ConversationSession(7, "Ana", "+55", LocalDate.of(2026, 12, 28), Shift.MORNING);
        var question = message(true, "Você estará em casa?\n1. Sim\n2. Não " + "a".repeat(200), null);

        BufferedImage one = read(renderer.png(session, List.of(question), 0, Map.of()));
        BufferedImage more = read(renderer.png(
                session, List.of(question, message(false, "1", null),
                        message(false, "(localização)", new Location(1, 2))), 3, Map.of()));

        assertThat(one.getWidth()).isEqualTo(720);
        assertThat(more.getHeight()).isGreaterThan(one.getHeight());
    }

    private static ChatMessage message(boolean fromCompany, String text, Location location) {
        return new ChatMessage(1, Channel.TELEGRAM, fromCompany, text, location, null, true, AT);
    }

    private static BufferedImage read(byte[] png) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(png));
    }
}
