package io.github.arthursouto.claraapi.messaging.application.usecase;

import io.github.arthursouto.claraapi.scheduling.domain.model.Check;
import io.github.arthursouto.claraapi.scheduling.domain.model.Location;
import io.github.arthursouto.claraapi.scheduling.domain.model.Reschedule;
import io.github.arthursouto.claraapi.scheduling.domain.model.Appointment;
import io.github.arthursouto.claraapi.messaging.application.port.out.ProcessedMessages;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRepository;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.messaging.domain.model.OutgoingMessage;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Set;
import java.util.HashSet;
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

    private long updates;
    private final Map<InvitationCode, Installation> stored = new HashMap<>();
    private final List<OutgoingMessage> sent = new ArrayList<>();
    private final List<Movement> movements = new ArrayList<>();
    private final InstallationRepository repository = new InstallationRepository() {
        @Override
        public Optional<Long> nextPendingVisit(ChatId chatId, LocalDate today) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Long> confirmedVisitsAhead(ChatId chatId, LocalDate today) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Installation> findByCode(InvitationCode code) {
            return Optional.ofNullable(stored.get(code));
        }

        @Override
        public Optional<Installation> findActiveByChat(ChatId chatId) {
            return Optional.empty();
        }

        @Override
        public void save(Installation installation, Movement movement) {
            stored.put(installation.code(), installation);
            movements.add(movement);
        }

        @Override
        public List<Appointment> findAllByChat(ChatId chatId) {
            return List.of();
        }

        @Override
        public Optional<Installation> findByNumber(ChatId chatId, long number) {
            return Optional.empty();
        }

        @Override
        public boolean knowsPlace(InvitationCode code) {
            return true;
        }

        @Override
        public Optional<String> addressOf(InvitationCode code) {
            return Optional.empty();
        }

        @Override
        public void saveAddressAnswer(InvitationCode code, boolean right) {
        }

        @Override
        public void saveNewAddress(InvitationCode code, String address) {
        }

        @Override
        public void saveLocation(InvitationCode code, Location location) {
            
        }

        @Override
        public void saveLandmark(InvitationCode code, String landmark) {
            
        }

        @Override
        public void saveCheck(InvitationCode code, Check check, boolean answer) {
        }

        @Override
        public void savePhoto(InvitationCode code, String photoId) {
        }

        @Override
        public void scheduleAgain(InvitationCode original, InvitationCode code, Reschedule when) {
            throw new AssertionError("Starting a conversation does not reschedule");
        }

        @Override
        public void recordAnswer(InvitationCode code, CustomerAnswer answer) {
            throw new AssertionError("Starting a conversation records no answer");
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
    private final Map<String, String> answered = new HashMap<>();
    private final Set<String> unsent = new HashSet<>();
    private final ProcessedMessages processed = new ProcessedMessages() {
        @Override
        public Optional<String> claim(ChatId chatId, String messageId) {
            String key = chatId.value() + ":" + messageId;
            if (!answered.containsKey(key)) {
                return Optional.empty();
            }
            return Optional.of(unsent.remove(key) ? answered.get(key) : "");
        }

        @Override
        public void remember(ChatId chatId, String messageId, String answer) {
            answered.put(chatId.value() + ":" + messageId, answer);
        }

        @Override
        public void failed(ChatId chatId, String messageId) {
            unsent.add(chatId.value() + ":" + messageId);
        }
    };
    private final StartConversationService service = new StartConversationService(
            repository,
            transaction,
            message -> {
                events.add("send");
                sent.add(message);
                return Optional.empty();
            },
            processed,
            "Acme", Recorders.into(new ArrayList<>()));

    @BeforeEach
    void storeInstallation() {
        stored.put(CODE, new Installation(CODE, "Ana", LocalDate.of(2026, 12, 29), Shift.AFTERNOON, null,
                InstallationStatus.PENDING, ConversationStep.NOT_STARTED));
    }

    @Test
    void linksTheChatAndAsksForConfirmation() {
        service.start(nextId(), CODE, CHAT);

        assertThat(stored.get(CODE).chatId()).isEqualTo(CHAT);
        assertThat(sent).containsExactly(CONFIRMATION);
    }

    @Test
    void waitsForTheAnswer() {
        service.start(nextId(), CODE, CHAT);

        assertThat(stored.get(CODE).step()).isEqualTo(ConversationStep.AWAITING_CONFIRMATION);
    }

    @Test
    void doesNotReopenAnAnsweredConversation() {
        service.start(nextId(), CODE, CHAT);
        stored.put(CODE, stored.get(CODE).confirm());
        sent.clear();

        service.start(nextId(), CODE, CHAT);

        assertThat(stored.get(CODE).status()).isEqualTo(InstallationStatus.CONFIRMED);
        assertThat(sent).containsExactly(new OutgoingMessage(
                CHAT, new MessageText("Sua resposta para essa instalação já foi registrada.")));
    }

    @Test
    void keepsTheHistoryOfTheLink() {
        service.start(nextId(), CODE, CHAT);
        service.start(nextId(), CODE, CHAT);

        assertThat(movements).containsExactly(Movement.CONVERSATION_STARTED, Movement.LINK_REOPENED);
    }

    @Test
    void sendsOnlyAfterTheTransactionCommits() {
        service.start(nextId(), CODE, CHAT);

        assertThat(events).containsExactly("begin", "commit", "send");
    }

    @Test
    void asksAgainInTheSameChat() {
        service.start(nextId(), CODE, CHAT);
        service.start(nextId(), CODE, CHAT);

        assertThat(sent).containsExactly(CONFIRMATION, CONFIRMATION);
    }

    @Test
    void tellsWhenTheInvitationIsUnknown() {
        service.start(nextId(), new InvitationCode("other"), CHAT);

        assertThat(sent).containsExactly(new OutgoingMessage(
                CHAT, new MessageText("Não encontrei esse convite. Confira o link que você recebeu.")));
    }

    @Test
    void doesNotAnswerAnotherChat() {
        service.start(nextId(), CODE, CHAT);
        sent.clear();

        assertThatThrownBy(() -> service.start(nextId(), CODE, new ChatId(6))).isInstanceOf(ConflictException.class);
        assertThat(stored.get(CODE).chatId()).isEqualTo(CHAT);
        assertThat(sent).isEmpty();
    }

    @Test
    void answersARedeliveryWithoutRecordingItAgain() {
        service.start("1", CODE, CHAT);
        service.start("1", CODE, CHAT);

        assertThat(sent).containsExactly(CONFIRMATION);
        assertThat(movements).containsExactly(Movement.CONVERSATION_STARTED);
    }

    @Test
    void refusesWithoutRevealingWhoTheInvitationBelongsTo() {
        service.refuse(CHAT);

        assertThat(sent).containsExactly(new OutgoingMessage(CHAT, new MessageText(
                "Não foi possível usar esse convite neste chat. Envie /agendamentos para ver os seus.")));
    }

    private String nextId() {
        return String.valueOf(++updates);
    }
}
