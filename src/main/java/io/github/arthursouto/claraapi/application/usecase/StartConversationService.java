package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.application.port.in.StartConversationUseCase;
import io.github.arthursouto.claraapi.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.domain.model.Movement;
import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;


public class StartConversationService implements StartConversationUseCase {

    private static final String UNKNOWN_INVITATION =
            "Não encontrei esse convite. Confira o link que você recebeu.";
    private static final String CONFIRMATION = """
            Olá, %s! Aqui é da %s. Sua instalação está marcada para %s, no turno da %s. \
            Você estará em casa para receber o técnico?

            %s""";

    // It does not say why, so as not to reveal anything about who the invitation belongs to.
    private static final String REFUSED_INVITATION =
            "Não foi possível usar esse convite neste chat. Envie /agendamentos para ver os seus.";

    private final InstallationRepository installations;
    private final TransactionRunner transaction;
    private final MessageSender messageSender;
    private final String companyName;
    private final ProcessedMessages processed;

    public StartConversationService(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ProcessedMessages processed,
            String companyName) {
        this.processed = processed;
        this.installations = installations;
        this.transaction = transaction;
        this.messageSender = messageSender;
        this.companyName = companyName;
    }

    @Override
    public void start(long updateId, InvitationCode code, ChatId chatId) {
        String answer = transaction.execute(
                () -> AnswerOnce.answer(processed, chatId, updateId, () -> link(code, chatId)));
        messageSender.send(new OutgoingMessage(chatId, new MessageText(answer)));
    }

    @Override
    public void refuse(ChatId chatId) {
        messageSender.send(new OutgoingMessage(chatId, new MessageText(REFUSED_INVITATION)));
    }

    private String link(InvitationCode code, ChatId chatId) {
        return installations.findByCode(code)
                .map(installation -> open(installation.linkTo(chatId)))
                .map(this::greeting)
                .orElse(UNKNOWN_INVITATION);
    }

    // Opening the link again must not reopen an answered conversation.
    private Installation open(Installation installation) {
        boolean first = installation.step() == ConversationStep.NOT_STARTED;
        Installation opened = first ? installation.askConfirmation() : installation;
        installations.save(opened, first ? Movement.CONVERSATION_STARTED : Movement.LINK_REOPENED);
        return opened;
    }

    private String greeting(Installation installation) {
        return ConversationMessages.question(installation, companyName);
    }
}
