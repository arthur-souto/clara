package io.github.arthursouto.claraapi.scheduling.application.usecase;

import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.NewInstallation;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegisterInstallationServiceTest {

    private final List<InvitationCode> registered = new ArrayList<>();
    private final TransactionRunner transaction = new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final RegisterInstallationService service = new RegisterInstallationService(
            registry(), transaction,
            Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC));
    private final NewInstallation installation = new NewInstallation(
            "Ana", "+5500000000000", "Rua de Teste, 1", LocalDate.of(2026, 12, 29), Shift.MORNING);

    private InstallationRegistry registry() {
        InstallationRegistry registry = mock(InstallationRegistry.class);
        doAnswer(call -> registered.add(call.getArgument(1))).when(registry).register(any(), any());
        return registry;
    }

    @Test
    void registersWithANewCodeEachTime() {
        InvitationCode first = service.register(installation);
        InvitationCode second = service.register(installation);

        assertThat(first).isNotEqualTo(second);
        assertThat(registered).containsExactly(first, second);
    }

    @Test
    void refusesADateThatHasPassed() {
        NewInstallation yesterday = new NewInstallation(
                "Ana", "+5500000000000", "Rua de Teste, 1", LocalDate.of(2026, 12, 28), Shift.MORNING);

        assertThatThrownBy(() -> service.register(yesterday)).isInstanceOf(BusinessRuleException.class);
        assertThat(registered).isEmpty();
    }
}
