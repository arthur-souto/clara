package io.github.arthursouto.claraapi.customers.application.usecase;

import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerAdministration;
import io.github.arthursouto.claraapi.customers.application.port.out.CustomerSpreadsheet;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ForbiddenException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerAccount;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerData;
import io.github.arthursouto.claraapi.customers.domain.model.CustomerRow;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CustomerAdministrationServiceTest {

    private static final UUID ADMIN = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();

    private final UserRepository users = mock(UserRepository.class);
    private final CustomerAdministration customers = mock(CustomerAdministration.class);
    private final CustomerSpreadsheet spreadsheet = mock(CustomerSpreadsheet.class);
    private final TransactionRunner transaction = new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final CustomerAdministrationService service =
            new CustomerAdministrationService(users, customers, spreadsheet, transaction);

    @BeforeEach
    void anAdministratorAndSomeoneElse() {
        when(users.findById(ADMIN))
                .thenReturn(Optional.of(new User(ADMIN, "Chefe", "chefe@exemplo.com", "h", true, false, true)));
        when(users.findById(OTHER)).thenReturn(Optional.of(new User(OTHER, "Ana", "ana@exemplo.com", "h")));
    }

    @Test
    void refusesWhoIsNotAnAdministrator() {
        assertThatThrownBy(() -> service.list(OTHER, "", false, false, new PageQuery(0, 50))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.delete(OTHER, 1)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.export(OTHER)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.importFile(OTHER, new byte[0])).isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(customers, spreadsheet);
    }

    @Test
    void importsNothingWhenALineIsWrong() {
        when(spreadsheet.read(any())).thenReturn(List.of(
                row(2, "Bia", "5190000"), row(3, "", "5191111"), row(4, "Caio", " 5190000 ")));

        assertThatThrownBy(() -> service.importFile(ADMIN, new byte[1]))
                .isInstanceOfSatisfying(ImportRejectedException.class, rejected -> assertThat(rejected.problems())
                        .extracting("line", "reason")
                        .containsExactly(tuple(3, "INVALID_NAME"), tuple(4, "DUPLICATE_PHONE")));
        verify(customers, never()).insert(any());
    }

    @Test
    void createsByPhoneAndUpdatesWhoAlreadyExists() {
        when(customers.findByPhone("5190000")).thenReturn(Optional.of(
                new CustomerAccount(9, "Bia", "5190000", "Rua 1", false, false, true, null, 1)));
        when(spreadsheet.read(any())).thenReturn(List.of(row(2, "Bia", "5190000"), row(3, "Caio", "5191111")));

        var result = service.importFile(ADMIN, new byte[1]);

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.updated()).isEqualTo(1);
        verify(customers).update(eq(9L), any());
    }

    private static CustomerRow row(int line, String name, String phone) {
        return new CustomerRow(line, new CustomerData(name, phone, "Rua 1", false, false));
    }
}
