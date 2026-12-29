package io.github.arthursouto.claraapi.infrastructure.adapter.out.whatsapp;

import io.github.arthursouto.claraapi.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.domain.model.Channel;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Against a stand-in for Meta: nothing leaves the machine. */
class WhatsAppAdaptersTest {

    private static final OutgoingMessage MESSAGE =
            new OutgoingMessage(new ChatId(Channel.WHATSAPP, 555188887777L), new MessageText("Olá"));

    private final RestClient.Builder builder = RestClient.builder().baseUrl("https://graph.test/v23.0");
    private final MockRestServiceServer meta = MockRestServiceServer.bindTo(builder).build();
    private final WhatsAppMessageSender sender = new WhatsAppMessageSender(builder.build(), "123");
    private final WhatsAppPhotoSource photos = new WhatsAppPhotoSource(builder.build(), List.of("fbsbx.com"));

    @Test
    void sendsFreeTextAndKeepsTheIdentifier() {
        meta.expect(requestTo("https://graph.test/v23.0/123/messages"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"messaging_product": "whatsapp", "to": "555188887777", "type": "text",
                         "text": {"body": "Olá"}}"""))
                .andRespond(withSuccess("{\"messages\": [{\"id\": \"wamid.Z\"}]}", MediaType.APPLICATION_JSON));

        assertThat(sender.send(MESSAGE)).contains("wamid.Z");
        meta.verify();
    }

    @Test
    void triesAgainLaterWhenTheTokenIsRefused() {
        meta.expect(requestTo("https://graph.test/v23.0/123/messages"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> sender.send(MESSAGE)).isInstanceOf(MessageDeliveryException.class);
    }

    @Test
    void givesUpOnAMessageThatIsRefused() {
        meta.expect(requestTo("https://graph.test/v23.0/123/messages"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        assertThatThrownBy(() -> sender.send(MESSAGE)).isInstanceOf(MessageRejectedException.class);
    }

    @Test
    void doesNotTakeTheTokenToAnAddressOutsideMeta() {
        meta.expect(requestTo("https://graph.test/v23.0/987"))
                .andRespond(withSuccess("{\"url\": \"https://fbsbx.com.example.org/x\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> photos.fetch("987")).isInstanceOf(ResourceNotFoundException.class);
        meta.verify();
    }
}
