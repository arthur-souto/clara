package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.domain.model.ChatId;
import io.github.arthursouto.claraapi.domain.model.Installation;
import io.github.arthursouto.claraapi.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.domain.model.MessageText;
import io.github.arthursouto.claraapi.domain.model.OutgoingMessage;
import io.github.arthursouto.claraapi.domain.model.Shift;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StartConversationServiceTest {

    private static final InvitationCode CODE = new InvitationCode("abc");
    private static final ChatId CHAT = new ChatId(5);
    private static final OutgoingMessage CONFIRMATION = new OutgoingMessage(CHAT, new MessageText("""
            Olá, Ana! Aqui é da Acme. Sua instalação está marcada para 29/12, no turno da tarde. \
            Você estará em casa para receber o técnico?

            1. Sim, estarei em casa
            2. Não estarei, quero reagendar
            3. Não quero mais a instalação"""));

    private final Map<InvitationCode, Installation> stored = new HashMap<>();
    private final List<OutgoingMessage> sent = new ArrayList<>();
    private final InstallationRepository repository = new InstallationRepository() {
        @Override
        public Optional<Installation> findByCode(InvitationCode code) {
            return Optional.ofNullable(stored.get(code));
        }

        @Override
        public void save(Installation installation) {
            stored.put(installation.code(), installation);
        }
    };
    private final List<String> events = new ArrayList<>();
    private final TransactionRunner transaction = new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            events.add("begin");
            T result = work.get();
            events.add("commit");
            return result;
        }
    };
    private final StartConversationService service = new StartConversationService(
            repository,
            transaction,
            message -> {
                events.add("send");
                sent.add(message);
            },
            "Acme");

    @BeforeEach
    void storeInstallation() {
        repository.save(new Installation(CODE, "Ana", LocalDate.of(2026, 12, 29), Shift.AFTERNOON, null));
    }

    @Test
    void linksTheChatAndAsksForConfirmation() {
        service.start(CODE, CHAT);

        assertThat(stored.get(CODE).chatId()).isEqualTo(CHAT);
        assertThat(sent).containsExactly(CONFIRMATION);
    }

    @Test
    void sendsOnlyAfterTheTransactionCommits() {
        service.start(CODE, CHAT);

        assertThat(events).containsExactly("begin", "commit", "send");
    }

    @Test
    void asksAgainInTheSameChat() {
        service.start(CODE, CHAT);
        service.start(CODE, CHAT);

        assertThat(sent).containsExactly(CONFIRMATION, CONFIRMATION);
    }

    @Test
    void tellsWhenTheInvitationIsUnknown() {
        service.start(new InvitationCode("other"), CHAT);

        assertThat(sent).containsExactly(new OutgoingMessage(
                CHAT, new MessageText("Não encontrei esse convite. Confira o link que você recebeu.")));
    }

    @Test
    void doesNotAnswerAnotherChat() {
        service.start(CODE, CHAT);
        sent.clear();

        assertThatThrownBy(() -> service.start(CODE, new ChatId(6))).isInstanceOf(ConflictException.class);
        assertThat(stored.get(CODE).chatId()).isEqualTo(CHAT);
        assertThat(sent).isEmpty();
    }
}
