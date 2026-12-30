package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;

import java.util.Optional;
import java.util.function.Supplier;

final class AnswerOnce {

    private AnswerOnce() {
    }

    /**
     * Must run inside a transaction, so that the answer is remembered only if the changes are kept. Empty when the
     * message was already answered.
     */
    static Optional<String> answer(
            ProcessedMessages processed, ChatId chatId, String messageId, Supplier<String> work) {
        Optional<String> repeated = processed.claim(chatId, messageId);
        if (repeated.isPresent()) {
            return repeated.filter(answer -> !answer.isEmpty());
        }
        String answer = work.get();
        processed.remember(chatId, messageId, answer);
        return Optional.of(answer);
    }
}
