package io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.simple.JdbcClient;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.entity.CustomerEntity;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.entity.InstallationEntity;
import org.springframework.data.domain.Limit;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatId;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationStep;
import io.github.arthursouto.claraapi.scheduling.domain.model.CustomerAnswer;
import io.github.arthursouto.claraapi.scheduling.domain.model.Installation;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationStatus;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.messaging.domain.model.MessageText;
import io.github.arthursouto.claraapi.scheduling.domain.model.Movement;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.customers.infrastructure.adapter.out.persistence.repository.CustomerJpaRepository;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.persistence.repository.InstallationJpaRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class JpaInstallationRepositoryTest {

    private final InstallationJpaRepository installations = mock(InstallationJpaRepository.class);
    private final CustomerJpaRepository customers = mock(CustomerJpaRepository.class);
    private final JpaInstallationRepository repository =
            new JpaInstallationRepository(installations, customers, mock(JdbcClient.class));

    @Test
    void savesTheStateBeforeRecordingTheMovement() {
        when(customers.linkChat("abc", 5)).thenReturn(1);

        repository.save(installation(new ChatId(5)), Movement.CONVERSATION_STARTED);

        InOrder order = inOrder(installations);
        order.verify(installations).updateState("abc", "PENDENTE", "AGUARDANDO_CONFIRMACAO", null, null);
        order.verify(installations).insertMovement("abc", "CONVERSA_INICIADA");
    }

    @Test
    void writesNothingWhenTheInstallationBelongsToAnotherChat() {
        when(customers.linkChat("abc", 5)).thenReturn(0);

        assertThatThrownBy(() -> repository.save(installation(new ChatId(5)), Movement.CONVERSATION_STARTED))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(installations);
    }

    @Test
    void reportsAChatThatAlreadyBelongsToAnotherCustomer() {
        when(customers.linkChat("abc", 5)).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> repository.save(installation(new ChatId(5)), Movement.CONVERSATION_STARTED))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(installations);
    }

    @Test
    void recordsTheCancellationReason() {
        repository.recordAnswer(new InvitationCode("abc"), CustomerAnswer.cancelled(new MessageText("mudei")));

        verify(installations).insertAnswer("abc", "CANCELOU", "mudei", null, null);
    }

    @Test
    void doesNotFallBackToAnOlderConversationOnceTheLastOneIsAnswered() {
        InstallationEntity answered = mock(InstallationEntity.class);
        CustomerEntity customer = mock(CustomerEntity.class);
        when(customer.getName()).thenReturn("Ana");
        when(customer.getChatId()).thenReturn(5L);
        when(answered.getCustomer()).thenReturn(customer);
        when(answered.getInviteCode()).thenReturn("abc");
        when(answered.getDate()).thenReturn(LocalDate.of(2026, 12, 29));
        when(answered.getShift()).thenReturn("MANHA");
        when(answered.getStatus()).thenReturn("CONFIRMADA");
        when(answered.getStep()).thenReturn("FINALIZADA");
        when(installations.findLastAskedByChatId(5, Limit.of(1))).thenReturn(List.of(answered));

        assertThat(repository.findActiveByChat(new ChatId(5))).isEmpty();
    }

    private static Installation installation(ChatId chatId) {
        return new Installation(new InvitationCode("abc"), "Ana", LocalDate.of(2026, 12, 29), Shift.MORNING,
                chatId, InstallationStatus.PENDING, ConversationStep.AWAITING_CONFIRMATION);
    }
}
