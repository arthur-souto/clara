package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationSession;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A recorder over a list, for the tests of the services that talk to customers. */
final class Recorders {

    private Recorders() {
    }

    static SessionRecorder into(List<String> kept) {
        ConversationArchive archive = new ConversationArchive() {
            @Override
            public void keep(InvitationCode session, ChatMessage message) {
                kept.add((message.fromCompany() ? "> " : "< ") + message.text());
            }

            @Override
            public void keep(InvitationCode session, ChatMessage message, String externalId) {
                keep(session, message);
            }

            @Override
            public void markUndelivered(Channel channel, String externalId) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void keepAttachment(String photoId, byte[] content) {
                kept.add("photo " + photoId);
            }

            @Override
            public Optional<byte[]> attachment(String photoId) {
                return Optional.empty();
            }

            @Override
            public Optional<ConversationSession> session(long appointment) {
                return Optional.empty();
            }

            @Override
            public PageResult<ChatMessage> messages(long appointment, PageQuery page) {
                return PageResult.of(List.of(), 0, page);
            }

            @Override
            public Optional<ChatMessage> message(long appointment, long id) {
                return Optional.empty();
            }

            @Override
            public List<ChatMessage> latest(long appointment, int limit) {
                return new ArrayList<>();
            }
        };
        return new SessionRecorder(
                archive, id -> new byte[] {1}, Clock.fixed(Instant.parse("2026-12-27T12:00:00Z"), ZoneOffset.UTC));
    }
}
