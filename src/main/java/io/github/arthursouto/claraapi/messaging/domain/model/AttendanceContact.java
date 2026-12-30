package io.github.arthursouto.claraapi.messaging.domain.model;

import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import java.time.Duration;
import java.time.Instant;

/** Where to write to somebody who is waiting, and when they last wrote. */
public record AttendanceContact(InvitationCode code, ChatId chatId, Instant lastHeard) {

    private static final Duration WHATSAPP_WINDOW = Duration.ofHours(24);

    /** WhatsApp only takes free text for a day after the customer writes; Telegram has no such limit. */
    public boolean reachableAt(Instant now) {
        return chatId.channel() != Channel.WHATSAPP || now.isBefore(lastHeard.plus(WHATSAPP_WINDOW));
    }
}
