package io.github.arthursouto.claraapi.messaging.application.port.out;

import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationSession;
import java.util.List;
import java.util.Map;

public interface ConversationImage {

    /**
     * The conversation drawn as a PNG.
     *
     * @param earlier how many messages before these were left out
     * @param photos  by photo identifier
     */
    byte[] png(ConversationSession session, List<ChatMessage> messages, long earlier, Map<String, byte[]> photos);
}
