package io.github.arthursouto.claraapi.messaging.application.usecase;

import java.util.concurrent.atomic.AtomicBoolean;
import java.time.Instant;
import java.util.Optional;
import io.github.arthursouto.claraapi.messaging.domain.model.IncomingMessage;
import io.github.arthursouto.claraapi.messaging.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.messaging.application.exceptions.MessageDeliveryException;
import io.github.arthursouto.claraapi.messaging.application.port.in.StartConversationUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.messaging.application.port.out.MessageSender;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;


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
    private final SessionRecorder recorder;

    public StartConversationService(
            InstallationRepository installations,
            TransactionRunner transaction,
            MessageSender messageSender,
            ProcessedMessages processed,
            String companyName,
            SessionRecorder recorder) {
        this.recorder = recorder;
        this.processed = processed;
        this.installations = installations;
        this.transaction = transaction;
        this.messageSender = messageSender;
        this.companyName = companyName;
    }

    @Override
    public void start(String messageId, InvitationCode code, ChatId chatId) {
        Instant received = recorder.now();
        AtomicBoolean opened = new AtomicBoolean();
        Optional<String> answer = transaction.execute(() -> AnswerOnce.answer(processed, chatId, messageId, () -> {
            String text = link(code, chatId, opened);
            if (opened.get()) {
                recorder.received(code, chatId.channel(),
                        new IncomingMessage(messageId, chatId, new MessageText("/start")), received);
            }
            return text;
        }));
        if (answer.isEmpty()) {
            return;
        }
        boolean delivered = false;
        Optional<String> sentAs = Optional.empty();
        try {
            sentAs = messageSender.send(new OutgoingMessage(chatId, new MessageText(answer.get())));
            delivered = true;
        } catch (MessageDeliveryException exception) {
            processed.failed(chatId, messageId);
            throw exception;
        } finally {
            if (opened.get()) {
                recorder.sent(code, chatId.channel(), answer.get(), delivered, sentAs);
            }
        }
    }

    @Override
    public void refuse(ChatId chatId) {
        messageSender.send(new OutgoingMessage(chatId, new MessageText(REFUSED_INVITATION)));
    }

    private String link(InvitationCode code, ChatId chatId, AtomicBoolean opened) {
        return installations.findByCode(code)
                .map(installation -> open(installation.linkTo(chatId)))
                .map(installation -> {
                    opened.set(true);
                    return installation;
                })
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
        return ConversationMessages.question(installation, companyName, installations);
    }
}
