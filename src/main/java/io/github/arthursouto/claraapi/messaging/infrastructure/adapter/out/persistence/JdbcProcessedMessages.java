package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.persistence;

import io.github.arthursouto.claraapi.messaging.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.infrastructure.logging.ChatLog;
import io.github.arthursouto.claraapi.shared.infrastructure.logging.JsonLog;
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
    public Optional<String> claim(ChatId chatId, String messageId) {
        int claimed = jdbc.sql("insert into mensagem_processada (canal, chat_id, mensagem_id) values (?, ?, ?) "
                        + "on conflict do nothing")
                .params(chatId.channel().name(), chatId.value(), messageId)
                .update();
        if (claimed == 1) {
            return Optional.empty();
        }
        JsonLog.info(LOGGER, "Repeated message, nothing changes", "message", ChatLog.of(chatId));
        // Taking the mark in the same statement lets only one of two repeated deliveries send it.
        int resend = jdbc.sql("update mensagem_processada set envio_falhou = false "
                        + "where canal = ? and chat_id = ? and mensagem_id = ? and envio_falhou")
                .params(chatId.channel().name(), chatId.value(), messageId)
                .update();
        if (resend == 0) {
            return Optional.of("");
        }
        return Optional.of(jdbc.sql(
                        "select resposta from mensagem_processada where canal = ? and chat_id = ? and mensagem_id = ?")
                .params(chatId.channel().name(), chatId.value(), messageId)
                .query(String.class)
                .single());
    }

    @Override
    public void remember(ChatId chatId, String messageId, String answer) {
        jdbc.sql("update mensagem_processada set resposta = ? where canal = ? and chat_id = ? and mensagem_id = ?")
                .params(answer, chatId.channel().name(), chatId.value(), messageId)
                .update();
    }

    @Override
    public void failed(ChatId chatId, String messageId) {
        jdbc.sql("update mensagem_processada set envio_falhou = true "
                        + "where canal = ? and chat_id = ? and mensagem_id = ?")
                .params(chatId.channel().name(), chatId.value(), messageId)
                .update();
    }
}
