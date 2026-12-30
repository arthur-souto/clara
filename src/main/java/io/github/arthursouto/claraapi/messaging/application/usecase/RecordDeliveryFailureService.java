package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.messaging.application.port.in.RecordDeliveryFailureUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;

public class RecordDeliveryFailureService implements RecordDeliveryFailureUseCase {

    private final ConversationArchive archive;

    public RecordDeliveryFailureService(ConversationArchive archive) {
        this.archive = archive;
    }

    @Override
    public void undelivered(Channel channel, String messageId) {
        archive.markUndelivered(channel, messageId);
    }
}
