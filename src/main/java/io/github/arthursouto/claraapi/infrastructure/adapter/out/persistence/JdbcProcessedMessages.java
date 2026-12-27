package io.github.arthursouto.claraapi.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.infrastructure.logging.ChatLog;
import io.github.arthursouto.claraapi.infrastructure.logging.JsonLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.util.Optional;

public class JdbcProcessedMessages implements ProcessedMessages {

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcProcessedMessages.class);

    private final JdbcClient jdbc;

    public JdbcProcessedMessages(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<String> claim(ChatId chatId, long updateId) {
        int claimed = jdbc.sql("insert into mensagem_processada (chat_id, update_id) values (?, ?) "
                        + "on conflict do nothing")
                .params(chatId.value(), updateId)
                .update();
        if (claimed == 1) {
            return Optional.empty();
        }
        JsonLog.info(LOGGER, "Repeated update, answering again without changes", "message",
                new ChatLog(chatId.value()));
        return Optional.of(jdbc.sql("select resposta from mensagem_processada where chat_id = ? and update_id = ?")
                .params(chatId.value(), updateId)
                .query(String.class)
                .single());
    }

    @Override
    public void remember(ChatId chatId, long updateId, String answer) {
        jdbc.sql("update mensagem_processada set resposta = ? where chat_id = ? and update_id = ?")
                .params(answer, chatId.value(), updateId)
                .update();
    }
}
