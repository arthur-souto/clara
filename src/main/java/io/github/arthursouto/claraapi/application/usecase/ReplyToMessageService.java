package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;

public class ReplyToMessageService implements ReplyToMessageUseCase {

    private static final String PREFIX = "Você disse: ";

    private final MessageSender messageSender;

    public ReplyToMessageService(MessageSender messageSender) {
        this.messageSender = messageSender;
    }

    @Override
    public void reply(IncomingMessage message) {
        MessageText text = new MessageText(PREFIX + message.text().value());
        messageSender.send(new OutgoingMessage(message.chatId(), text));
    }
}
