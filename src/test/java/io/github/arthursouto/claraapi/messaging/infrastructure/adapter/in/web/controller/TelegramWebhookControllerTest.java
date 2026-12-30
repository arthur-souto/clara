package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.messaging.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.in.StartConversationUseCase;
import io.github.arthursouto.claraapi.messaging.domain.exceptions.InvalidMessageTextException;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.TelegramProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// A autenticação é testada em SecurityTest.
@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(
        controllers = TelegramWebhookController.class,
        properties = {"telegram.bot-token=test-token", "telegram.webhook-secret=test-secret"})
@EnableConfigurationProperties(TelegramProperties.class)
class TelegramWebhookControllerTest {

    private static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";
    private static final String TEXT_UPDATE = """
            {"update_id": 1, "message": {"message_id": 2, "chat": {"id": -10, "type": "group"}, "text": "oi"}}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReplyToMessageUseCase replyToMessage;

    @MockitoBean
    private StartConversationUseCase startConversation;

    @Test
    void repliesToTextMessage() throws Exception {
        mockMvc.perform(update(TEXT_UPDATE).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isOk());

        verify(replyToMessage).reply(new IncomingMessage("1", new ChatId(-10), new MessageText("oi")));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"update_id\": 1}",
            "{\"update_id\": 1, \"message\": {\"chat\": {\"id\": 5}}}",
            "{\"update_id\": 1, \"edited_message\": {\"chat\": {\"id\": 5}, \"text\": \"oi\"}}"
    })
    void ignoresUpdateWithoutMessageOrText(String body) throws Exception {
        mockMvc.perform(update(body).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isOk());

        verifyNoInteractions(replyToMessage);
    }

    @Test
    void startsConversationFromInvitationLink() throws Exception {
        String body = """
                {"update_id": 1, "message": {"chat": {"id": 5}, "text": "/start abc"}}
                """;

        mockMvc.perform(update(body).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isOk());

        verify(startConversation).start("1", new InvitationCode("abc"), new ChatId(5));
        verifyNoInteractions(replyToMessage);
    }

    @Test
    void tellsTheChatWhenTheInvitationIsRefused() throws Exception {
        String body = """
                {"update_id": 1, "message": {"chat": {"id": 5}, "text": "/start abc"}}
                """;
        doThrow(new io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException("linked"))
                .when(startConversation).start("1", new InvitationCode("abc"), new ChatId(5));

        mockMvc.perform(update(body).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isOk());

        verify(startConversation).refuse(new ChatId(5));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/start", "/start a b", "/startabc", "oi /start abc"})
    void repliesWhenTextIsNotAnInvitation(String text) throws Exception {
        String body = """
                {"update_id": 1, "message": {"chat": {"id": 5}, "text": "%s"}}
                """.formatted(text);

        mockMvc.perform(update(body).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isOk());

        verify(replyToMessage).reply(new IncomingMessage("1", new ChatId(5), new MessageText(text)));
        verifyNoInteractions(startConversation);
    }

    @Test
    void forbidsMissingSecret() throws Exception {
        mockMvc.perform(update(TEXT_UPDATE))
                .andExpect(status().isForbidden());

        verifyNoInteractions(replyToMessage);
    }

    @Test
    void forbidsWrongSecret() throws Exception {
        mockMvc.perform(update(TEXT_UPDATE).header(SECRET_HEADER, "wrong"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(replyToMessage);
    }

    @Test
    void acknowledgesInvalidDomainData() throws Exception {
        String body = """
                {"message": {"chat": {"id": 0}, "text": "oi"}}
                """;

        mockMvc.perform(update(body).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isOk());

        verifyNoInteractions(replyToMessage);
    }

    @Test
    void acknowledgesDomainExceptionFromUseCase() throws Exception {
        doThrow(new InvalidMessageTextException("too long")).when(replyToMessage).reply(any());

        mockMvc.perform(update(TEXT_UPDATE).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isOk());
    }

    @Test
    void acknowledgesRejectedMessage() throws Exception {
        doThrow(new MessageRejectedException("rejected")).when(replyToMessage).reply(any());

        mockMvc.perform(update(TEXT_UPDATE).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isOk());
    }

    @Test
    void returnsBadGatewayOnDeliveryFailure() throws Exception {
        doThrow(new MessageDeliveryException("failed")).when(replyToMessage).reply(any());

        mockMvc.perform(update(TEXT_UPDATE).header(SECRET_HEADER, "test-secret"))
                .andExpect(status().isBadGateway());
    }

    private static MockHttpServletRequestBuilder update(String body) {
        return post("/telegram/webhook").contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
