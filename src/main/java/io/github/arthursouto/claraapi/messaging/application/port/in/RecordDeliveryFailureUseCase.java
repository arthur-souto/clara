package io.github.arthursouto.claraapi.messaging.application.port.in;

import io.github.arthursouto.claraapi.messaging.domain.model.Channel;

public interface RecordDeliveryFailureUseCase {

    /** The channel accepted a message and later said it did not reach the person. */
    void undelivered(Channel channel, String messageId);
}
