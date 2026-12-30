package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.messaging.application.port.out.PhotoSource;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/** Keeps what is said in a scheduling session. Menus, lists and loose greetings are not part of one. */
public class SessionRecorder {

    private final ConversationArchive archive;
    private final PhotoSource photos;
    private final Clock clock;

    public SessionRecorder(ConversationArchive archive, PhotoSource photos, Clock clock) {
        this.archive = archive;
        this.photos = photos;
        this.clock = clock;
    }

    Instant now() {
        return clock.instant();
    }

    void received(InvitationCode session, Channel channel, IncomingMessage message, Instant at) {
        String text = message.text().value();
        // The code in the link is what opens the invitation: it is not kept in the evidence.
        archive.keep(session, new ChatMessage(0, channel, false, text.startsWith("/start") ? "/start" : text,
                message.location(), message.photoId(), true, at));
    }

    void sent(InvitationCode session, Channel channel, String text, boolean delivered) {
        sent(session, channel, text, delivered, Optional.empty());
    }

    void sent(InvitationCode session, Channel channel, String text, boolean delivered, Optional<String> externalId) {
        ChatMessage message = new ChatMessage(0, channel, true, text, null, null, delivered, clock.instant());
        externalId.ifPresentOrElse(
                id -> archive.keep(session, message, id), () -> archive.keep(session, message));
    }

    /** Copies a photo while the channel still has it. A failure leaves only the identifier. */
    void copyPhoto(String photoId) {
        try {
            archive.keepAttachment(photoId, photos.fetch(photoId));
        } catch (ResourceNotFoundException exception) {
            // It is asked to the channel again when somebody opens it.
        }
    }
}
