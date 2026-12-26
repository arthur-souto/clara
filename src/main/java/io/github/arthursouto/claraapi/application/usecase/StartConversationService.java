package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.in.StartConversationUseCase;
import io.github.arthursouto.claraapi.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;
import io.github.arthursouto.claraapi.domain.model.Shift;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class StartConversationService implements StartConversationUseCase {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM");
    private static final String UNKNOWN_INVITATION =
            "Não encontrei esse convite. Confira o link que você recebeu.";
    private static final String CONFIRMATION = """
            Olá, %s! Aqui é da %s. Sua instalação está marcada para %s, no turno da %s. \
            Você estará em casa para receber o técnico?

            1. Sim, estarei em casa
            2. Não estarei, quero reagendar
            3. Não quero mais a instalação""";

    private final InstallationRepository installations;
    private final TransactionRunner transaction;
    private final MessageSender messageSender;
    private final String companyName;

    public StartConversationService(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            String companyName) {
        this.installations = installations;
        this.transaction = transaction;
        this.messageSender = messageSender;
        this.companyName = companyName;
    }

    @Override
    public void start(InvitationCode code, ChatId chatId) {
        transaction.execute(() -> link(code, chatId)).ifPresentOrElse(
                this::confirm,
                () -> send(chatId, UNKNOWN_INVITATION));
    }

    private Optional<Installation> link(InvitationCode code, ChatId chatId) {
        Optional<Installation> linked = installations.findByCode(code)
                .map(installation -> installation.linkTo(chatId));
        linked.ifPresent(installations::save);
        return linked;
    }

    private void confirm(Installation installation) {
        send(installation.chatId(), CONFIRMATION.formatted(
                installation.customerName(),
                companyName,
                installation.date().format(DATE_FORMAT),
                describe(installation.shift())));
    }

    private void send(ChatId chatId, String text) {
        messageSender.send(new OutgoingMessage(chatId, new MessageText(text)));
    }

    private static String describe(Shift shift) {
        return switch (shift) {
            case MORNING -> "manhã";
            case AFTERNOON -> "tarde";
        };
    }
}
