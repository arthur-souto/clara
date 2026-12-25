package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.domain.exceptions.InvalidMessageTextException;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReplyToMessageServiceTest {

    private final List<OutgoingMessage> sent = new ArrayList<>();
    private final ReplyToMessageService service = new ReplyToMessageService(sent::add);

    @Test
    void repliesInTheSameChat() {
        service.reply(new IncomingMessage(new ChatId(-7), new MessageText("oi")));

        assertThat(sent).containsExactly(new OutgoingMessage(new ChatId(-7), new MessageText("Você disse: oi")));
    }

    @Test
    void doesNotSendWhenTheReplyExceedsTheLimit() {
        IncomingMessage message = new IncomingMessage(new ChatId(1), new MessageText("a".repeat(4096)));

        assertThatThrownBy(() -> service.reply(message)).isInstanceOf(InvalidMessageTextException.class);
        assertThat(sent).isEmpty();
    }
}
