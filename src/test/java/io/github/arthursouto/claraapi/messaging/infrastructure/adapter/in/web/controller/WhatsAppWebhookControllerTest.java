package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.in.web.controller;

import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.port.in.RecordDeliveryFailureUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.in.ReplyToMessageUseCase;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.messaging.infrastructure.config.WhatsAppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(
        controllers = WhatsAppWebhookController.class,
        properties = {"whatsapp.access-token=token", "whatsapp.phone-number-id=123",
                "whatsapp.app-secret=app-secret", "whatsapp.verify-token=verify-me"})
@EnableConfigurationProperties(WhatsAppProperties.class)
class WhatsAppWebhookControllerTest {

    private static final ChatId CHAT = new ChatId(Channel.WHATSAPP, 555188887777L);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReplyToMessageUseCase replyToMessage;

    @MockitoBean
    private RecordDeliveryFailureUseCase recordFailure;

    @Test
    void answersTheAddressCheckOnlyWithTheRightToken() throws Exception {
        mockMvc.perform(get("/whatsapp/webhook").param("hub.mode", "subscribe")
                        .param("hub.verify_token", "verify-me").param("hub.challenge", "1234"))
                .andExpect(status().isOk())
                .andExpect(content().string("1234"));
        mockMvc.perform(get("/whatsapp/webhook").param("hub.mode", "subscribe")
                        .param("hub.verify_token", "wrong").param("hub.challenge", "1234"))
                .andExpect(status().isForbidden());
    }

    @Test
    void refusesABodyThatWasNotSignedWithTheAppSecret() throws Exception {
        String body = message("\"type\": \"text\", \"text\": {\"body\": \"oi\"}");

        send(body, sign(body + " ")).andExpect(status().isForbidden());
        mockMvc.perform(post("/whatsapp/webhook").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());

        verifyNoInteractions(replyToMessage, recordFailure);
    }

    @Test
    void repliesToTextLocationAndPhoto() throws Exception {
        deliver(message("\"type\": \"text\", \"text\": {\"body\": \"oi\"}")).andExpect(status().isOk());
        deliver(message("\"type\": \"location\", \"location\": {\"latitude\": -29.5, \"longitude\": -51.25}"))
                .andExpect(status().isOk());
        deliver(message("\"type\": \"image\", \"image\": {\"id\": \"987\"}")).andExpect(status().isOk());

        verify(replyToMessage).reply(new IncomingMessage("wamid.X", CHAT, new MessageText("oi")));
        verify(replyToMessage).reply(new IncomingMessage(
                "wamid.X", CHAT, new MessageText("(localização)"), new Location(-29.5, -51.25)));
        verify(replyToMessage).reply(new IncomingMessage(
                "wamid.X", CHAT, new MessageText("(foto)"), null, "wa:987"));
    }

    @Test
    void readsATappedOptionAsItsCommand() throws Exception {
        deliver(message("\"type\": \"interactive\", \"interactive\": {\"button_reply\": "
                + "{\"id\": \"/remarcar_30\"}}")).andExpect(status().isOk());
        deliver(message("\"type\": \"interactive\", \"interactive\": {\"list_reply\": "
                + "{\"id\": \"/responder_7\"}}")).andExpect(status().isOk());

        verify(replyToMessage).reply(new IncomingMessage("wamid.X", CHAT, new MessageText("/remarcar_30")));
        verify(replyToMessage).reply(new IncomingMessage("wamid.X", CHAT, new MessageText("/responder_7")));
    }

    @Test
    void recordsAMessageThatWasNotDelivered() throws Exception {
        deliver(change("123", "\"statuses\": [{\"id\": \"wamid.S\", \"status\": \"failed\", "
                + "\"errors\": [{\"code\": 131047}]}, {\"id\": \"wamid.T\", \"status\": \"read\"}]"))
                .andExpect(status().isOk());

        verify(recordFailure).undelivered(Channel.WHATSAPP, "wamid.S");
        verifyNoInteractions(replyToMessage);
    }

    @Test
    void ignoresAnotherNumberOfTheAccount() throws Exception {
        deliver(change("999", "\"messages\": [{\"id\": \"wamid.X\", \"from\": \"555188887777\", "
                + "\"type\": \"text\", \"text\": {\"body\": \"oi\"}}]")).andExpect(status().isOk());

        verifyNoInteractions(replyToMessage);
    }

    @Test
    void asksForADeliveryAgainWhenTheAnswerCouldNotBeSent() throws Exception {
        doThrow(new MessageDeliveryException("down")).when(replyToMessage).reply(any());

        deliver(message("\"type\": \"text\", \"text\": {\"body\": \"oi\"}"))
                .andExpect(status().isBadGateway());
    }

    private static String message(String content) {
        return change("123", "\"messages\": [{\"id\": \"wamid.X\", \"from\": \"555188887777\", "
                + content + "}]");
    }

    private static String change(String number, String content) {
        return "{\"object\": \"whatsapp_business_account\", \"entry\": [{\"changes\": [{\"value\": "
                + "{\"metadata\": {\"phone_number_id\": \"" + number + "\"}, " + content + "}}]}]}";
    }

    private ResultActions deliver(String body) throws Exception {
        return send(body, sign(body));
    }

    private ResultActions send(String body, String signature) throws Exception {
        return mockMvc.perform(post("/whatsapp/webhook").contentType(MediaType.APPLICATION_JSON)
                .content(body).header("X-Hub-Signature-256", signature));
    }

    private static String sign(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("app-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }
}
