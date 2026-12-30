package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.telegram;

import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TelegramMessageSenderTest {

    private static final String BASE_URL = "https://telegram.test/bot123:fake-token";
    private static final OutgoingMessage MESSAGE = new OutgoingMessage(new ChatId(-10), new MessageText("oi"));

    private MockRestServiceServer server;
    private TelegramMessageSender sender;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        server = MockRestServiceServer.bindTo(builder).build();
        sender = new TelegramMessageSender(builder.build());
    }

    @AfterEach
    void verifyRequest() {
        server.verify();
    }

    @Test
    void postsTheMessage() {
        server.expect(requestTo(BASE_URL + "/sendMessage"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"chat_id": -10, "text": "oi"}
                        """))
                .andRespond(withSuccess());

        sender.send(MESSAGE);
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404})
    void rejectsOnClientError(int status) {
        server.expect(requestTo(BASE_URL + "/sendMessage"))
                .andRespond(withStatus(HttpStatus.valueOf(status)));

        assertThatThrownBy(() -> sender.send(MESSAGE))
                .isInstanceOf(MessageRejectedException.class)
                .hasMessageNotContaining("fake-token")
                .hasNoCause();
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 500, 502, 503})
    void failsDeliveryOnRetryableStatus(int status) {
        server.expect(requestTo(BASE_URL + "/sendMessage"))
                .andRespond(withStatus(HttpStatus.valueOf(status)));

        assertThatThrownBy(() -> sender.send(MESSAGE))
                .isInstanceOf(MessageDeliveryException.class)
                .hasMessageNotContaining("fake-token")
                .hasNoCause();
    }

    @Test
    void failsDeliveryOnNetworkError() {
        server.expect(requestTo(BASE_URL + "/sendMessage"))
                .andRespond(withException(new IOException("connection reset")));

        assertThatThrownBy(() -> sender.send(MESSAGE))
                .isInstanceOf(MessageDeliveryException.class)
                .hasMessageNotContaining("fake-token")
                .hasNoCause();
    }
}
