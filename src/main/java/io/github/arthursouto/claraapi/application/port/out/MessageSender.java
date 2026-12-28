package io.github.arthursouto.claraapi.application.port.out;

import io.github.arthursouto.claraapi.domain.model.Channel;
import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;

public interface MessageSender {

    void send(OutgoingMessage message);

    /** Where the messages go; another channel says which it is. */
    default Channel channel() {
        return Channel.TELEGRAM;
    }
}
