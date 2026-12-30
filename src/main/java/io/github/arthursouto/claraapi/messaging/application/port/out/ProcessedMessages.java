package io.github.arthursouto.claraapi.messaging.application.port.out;

import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;

import java.util.Optional;

/** Remembers the answer to each message, because a channel may deliver the same one more than once. */
public interface ProcessedMessages {

    /**
     * Claims the message within the current transaction. Empty on the first delivery. On a repeated one, the answer
     * to send again when sending it failed, or an empty text when there is nothing left to send. A concurrent
     * delivery of the same message waits for the first one to finish.
     */
    Optional<String> claim(ChatId chatId, String messageId);

    void remember(ChatId chatId, String messageId, String answer);

    /** The answer could not be sent: the next delivery of the message sends it. */
    void failed(ChatId chatId, String messageId);
}
