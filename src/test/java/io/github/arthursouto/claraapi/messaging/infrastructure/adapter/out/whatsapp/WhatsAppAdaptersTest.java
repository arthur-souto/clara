package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.whatsapp;

import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageRejectedException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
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
    void turnsTheCommandsIntoButtons() {
        meta.expect(requestTo("https://graph.test/v23.0/123/messages"))
                .andExpect(content().json("""
                        {"messaging_product": "whatsapp", "to": "555188887777", "type": "interactive",
                         "interactive": {"type": "button",
                          "body": {"text": "Qual delas?\\n\\nNº 32, 20/01, no turno da manhã\\nNº 30, 08/01, no turno da tarde\\n\\nToque em um botão para escolher."},
                          "action": {"buttons": [
                           {"type": "reply", "reply": {"id": "/remarcar_32", "title": "20/01 manhã"}},
                           {"type": "reply", "reply": {"id": "/remarcar_30", "title": "08/01 tarde"}}]}}}""",
                        true))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        sender.send(new OutgoingMessage(MESSAGE.chatId(), new MessageText("""
                Qual delas?

                Nº 32, 20/01, no turno da manhã → /remarcar_32
                Nº 30, 08/01, no turno da tarde → /remarcar_30""")));

        meta.verify();
    }

    @Test
    void usesAListForMoreThanThreeAndTellsEqualOptionsApart() {
        var choices = WhatsAppChoices.of("""
                Nº 1, 08/01, manhã: aguardando sua resposta → /responder_1
                Nº 2, 08/01, manhã: aguardando sua resposta → /responder_2
                Nº 3, 09/01, tarde: aguardando sua resposta → /responder_3
                Nº 4, 10/01, tarde: aguardando sua resposta → /responder_4""").orElseThrow();

        assertThat(choices.type()).isEqualTo("list");
        assertThat(choices.action().sections().getFirst().rows())
                .extracting(WhatsAppChoices.Reply::title)
                .containsExactly("08/01 manhã nº 1", "08/01 manhã nº 2", "09/01 tarde", "10/01 tarde");
    }

    @Test
    void offersTheMenuAsButtons() {
        var menu = WhatsAppChoices.of("""
                Olá! O que você quer fazer?

                /agendamentos para ver todos
                /pendentes para responder""").orElseThrow();

        assertThat(menu.body().text()).isEqualTo("Olá! O que você quer fazer?");
        assertThat(menu.action().buttons())
                .extracting(button -> button.reply().id())
                .containsExactly("/agendamentos", "/pendentes");
    }

    @Test
    void leavesTheMenuOutOfARepeatedQuestion() {
        String reminder = """
                Haverá um adulto no local?

                /agendamentos para ver todos
                /pendentes para responder""";

        assertThat(WhatsAppChoices.of(reminder)).isEmpty();
        assertThat(WhatsAppChoices.plain(reminder)).isEqualTo("Haverá um adulto no local?");
    }

    @Test
    void turnsTheHintOfACommandIntoAButton() {
        var notFound = WhatsAppChoices.of("Não encontrei esse agendamento. Envie /pendentes para ver a lista.")
                .orElseThrow();

        assertThat(notFound.body().text()).isEqualTo("Não encontrei esse agendamento.");
        assertThat(notFound.action().buttons()).singleElement()
                .extracting(button -> button.reply().id()).isEqualTo("/pendentes");
    }

    @Test
    void offersTheAnswersToTheMainQuestionAsButtons() {
        var question = WhatsAppChoices.of("""
                Você estará em casa para receber o técnico?

                1. Sim, estarei em casa
                2. Não estarei, quero reagendar
                3. Não quero mais a instalação

                /agendamentos para ver todos
                /pendentes para responder""").orElseThrow();

        assertThat(question.body().text()).isEqualTo("Você estará em casa para receber o técnico?");
        assertThat(question.action().buttons())
                .extracting(button -> button.reply().id() + " " + button.reply().title())
                .containsExactly("1 Sim, estarei", "2 Quero reagendar", "3 Cancelar visita");
    }

    @Test
    void offersOnlyTheTwoAnswersThatAreLeftAfterABareNo() {
        var question = WhatsAppChoices.of("""
                Entendi. Você quer outro dia ou não quer mais a instalação?

                2. Quero reagendar
                3. Não quero mais a instalação""").orElseThrow();

        assertThat(question.action().buttons())
                .extracting(button -> button.reply().id())
                .containsExactly("2", "3");
    }

    @ParameterizedTest
    @MethodSource("shortQuestions")
    void offersTheShortAnswersAsButtons(String text, String body, List<String> answers) {
        var question = WhatsAppChoices.of(text).orElseThrow();

        assertThat(question.body().text()).isEqualTo(body);
        assertThat(question.action().buttons())
                .extracting(button -> button.reply().id() + " " + button.reply().title())
                .containsExactlyElementsOf(answers);
    }

    static Stream<Arguments> shortQuestions() {
        return Stream.of(
                arguments("O endereço está certo?\n1. Sim\n2. Não",
                        "O endereço está certo?", List.of("1 Sim", "2 Não")),
                arguments("Responda (ou responda \"pular\").\n\nHaverá um adulto no local?\n1. Sim\n2. Não",
                        "Responda (ou responda \"pular\").\n\nHaverá um adulto no local?",
                        List.of("1 Sim", "2 Não", "pular Pular")),
                arguments("Qual turno você prefere?\n\n1. Manhã\n2. Tarde\n\n"
                                + "Se preferir manter a visita como está, responda \"voltar\".",
                        "Qual turno você prefere?", List.of("1 Manhã", "2 Tarde", "voltar Manter visita")));
    }

    @Test
    void triesAgainLaterWhenTheTokenIsRefused() {
        meta.expect(requestTo("https://graph.test/v23.0/123/messages"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> sender.send(MESSAGE)).isInstanceOf(MessageDeliveryException.class);
    }

    @Test
    void triesAgainLaterWhenOneCustomerWasWrittenToTooOften() {
        meta.expect(requestTo("https://graph.test/v23.0/123/messages"))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\": {\"code\": 131056}}"));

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
