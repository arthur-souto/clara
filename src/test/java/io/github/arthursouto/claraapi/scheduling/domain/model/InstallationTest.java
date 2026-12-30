package io.github.arthursouto.claraapi.scheduling.domain.model;

import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.scheduling.domain.exceptions.InvalidInstallationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InstallationTest {

    private static final InvitationCode CODE = new InvitationCode("abc");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 29);

    private final Installation installation = new Installation(CODE, "Ana", DATE, Shift.MORNING, null,
            InstallationStatus.PENDING, ConversationStep.NOT_STARTED);

    @Test
    void linksToAChat() {
        assertThat(installation.linkTo(new ChatId(5)).chatId()).isEqualTo(new ChatId(5));
    }

    @Test
    void acceptsTheSameChatAgain() {
        Installation linked = installation.linkTo(new ChatId(5));

        assertThat(linked.linkTo(new ChatId(5))).isEqualTo(linked);
    }

    @Test
    void rejectsAnotherChat() {
        Installation linked = installation.linkTo(new ChatId(5));

        assertThatThrownBy(() -> linked.linkTo(new ChatId(6))).isInstanceOf(ConflictException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void rejectsEmptyCustomerName(String name) {
        assertThatThrownBy(() -> new Installation(
                CODE, name, DATE, Shift.MORNING, null, InstallationStatus.PENDING, ConversationStep.NOT_STARTED))
                .isInstanceOf(InvalidInstallationException.class);
    }

    @Test
    void confirms() {
        Installation confirmed = installation.askConfirmation().confirm();

        assertState(confirmed, InstallationStatus.CONFIRMED, ConversationStep.FINISHED);
    }

    @Test
    void cancelsAfterTheReason() {
        Installation awaitingReason = installation.askConfirmation().askCancellationReason();

        assertState(awaitingReason, InstallationStatus.PENDING, ConversationStep.AWAITING_REASON);
        assertState(awaitingReason.cancel(), InstallationStatus.CANCELLATION_REQUESTED, ConversationStep.FINISHED);
    }

    @Test
    void repeatsOnceAndThenForwardsToAnAttendant() {
        Installation retrying = installation.askConfirmation().misunderstood();

        assertState(retrying, InstallationStatus.PENDING, ConversationStep.AWAITING_CONFIRMATION_RETRY);
        assertState(retrying.misunderstood(), InstallationStatus.IN_SERVICE, ConversationStep.FINISHED);
    }

    @Test
    void acceptsAnAnswerAfterTheRetry() {
        Installation retrying = installation.askConfirmation().misunderstood();

        assertState(retrying.confirm(), InstallationStatus.CONFIRMED, ConversationStep.FINISHED);
    }

    @Test
    void rejectsAnswersOutOfStep() {
        assertThatThrownBy(installation::confirm).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(installation::cancel).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> installation.askConfirmation().confirm().misunderstood())
                .isInstanceOf(BusinessRuleException.class);
    }

    private static void assertState(Installation actual, InstallationStatus status, ConversationStep step) {
        assertThat(actual.status()).isEqualTo(status);
        assertThat(actual.step()).isEqualTo(step);
    }
}
