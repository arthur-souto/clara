package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.socket;

import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationSession;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;

import java.util.List;
import java.util.Optional;

/** Tells the panels whenever a message is kept or turns out not to have arrived. */
public class NotifyingConversationArchive implements ConversationArchive {

    private final ConversationArchive archive;
    private final PanelEvents events;

    public NotifyingConversationArchive(ConversationArchive archive, PanelEvents events) {
        this.archive = archive;
        this.events = events;
    }

    @Override
    public void keep(InvitationCode session, ChatMessage message) {
        archive.keep(session, message);
        events.changed();
    }

    @Override
    public void keep(InvitationCode session, ChatMessage message, String externalId) {
        archive.keep(session, message, externalId);
        events.changed();
    }

    @Override
    public void markUndelivered(Channel channel, String externalId) {
        archive.markUndelivered(channel, externalId);
        events.changed();
    }

    @Override
    public void keepAttachment(String photoId, byte[] content) {
        archive.keepAttachment(photoId, content);
    }

    @Override
    public Optional<byte[]> attachment(String photoId) {
        return archive.attachment(photoId);
    }

    @Override
    public Optional<ConversationSession> session(long appointment) {
        return archive.session(appointment);
    }

    @Override
    public PageResult<ChatMessage> messages(long appointment, PageQuery page) {
        return archive.messages(appointment, page);
    }

    @Override
    public Optional<ChatMessage> message(long appointment, long id) {
        return archive.message(appointment, id);
    }

    @Override
    public List<ChatMessage> latest(long appointment, int limit) {
        return archive.latest(appointment, limit);
    }
}
