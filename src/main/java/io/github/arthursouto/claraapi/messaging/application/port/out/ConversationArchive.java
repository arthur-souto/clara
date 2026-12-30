package io.github.arthursouto.claraapi.messaging.application.port.out;

import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationSession;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import java.util.List;
import java.util.Optional;

public interface ConversationArchive {

    void keep(InvitationCode session, ChatMessage message);

    /** A message sent that the channel identified, so that a later failure can be found. */
    void keep(InvitationCode session, ChatMessage message, String externalId);

    void markUndelivered(Channel channel, String externalId);

    void keepAttachment(String photoId, byte[] content);

    Optional<byte[]> attachment(String photoId);

    Optional<ConversationSession> session(long appointment);

    /** Page 0 holds the latest messages; inside a page they are in the order they were said. */
    PageResult<ChatMessage> messages(long appointment, PageQuery page);

    Optional<ChatMessage> message(long appointment, long id);

    /** The latest messages, in the order they were said. */
    List<ChatMessage> latest(long appointment, int limit);
}
