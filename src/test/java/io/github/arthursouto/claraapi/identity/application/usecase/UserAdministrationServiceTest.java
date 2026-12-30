package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserAdministration;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.identity.application.port.out.UserSpreadsheet;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ForbiddenException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import io.github.arthursouto.claraapi.identity.domain.model.UserAccount;
import io.github.arthursouto.claraapi.identity.domain.model.UserData;
import io.github.arthursouto.claraapi.identity.domain.model.UserRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class UserAdministrationServiceTest {

    private static final UUID ADMIN = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();

    private final UserRepository users = mock(UserRepository.class);
    private final UserAdministration administration = mock(UserAdministration.class);
    private final UserSpreadsheet spreadsheet = mock(UserSpreadsheet.class);
    private final PasswordHasher hasher = mock(PasswordHasher.class);
    private final RefreshTokenStore refreshTokens = mock(RefreshTokenStore.class);
    private final TransactionRunner transaction = new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final UserAdministrationService service = new UserAdministrationService(users, administration,
            spreadsheet, hasher, refreshTokens, mock(PhotoStorage.class), transaction, Clock.systemUTC());

    @BeforeEach
    void anAdministratorAndSomeoneElse() {
        when(users.findById(ADMIN))
                .thenReturn(Optional.of(new User(ADMIN, "Chefe", "chefe@exemplo.com", "h", true, false, true)));
        when(users.findById(OTHER)).thenReturn(Optional.of(new User(OTHER, "Ana", "ana@exemplo.com", "h")));
        when(hasher.hash(any())).thenReturn("hash");
    }

    @Test
    void refusesWhoIsNotAnAdministrator() {
        assertThatThrownBy(() -> service.list(OTHER, "", false, new PageQuery(0, 50))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.delete(OTHER, ADMIN)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.export(OTHER)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.importFile(OTHER, new byte[0])).isInstanceOf(ForbiddenException.class);
        verifyNoInteractions(spreadsheet);
        verify(administration, never()).delete(any());
    }

    @Test
    void doesNotLetAdministratorsDeleteThemselves() {
        assertThatThrownBy(() -> service.delete(ADMIN, ADMIN)).isInstanceOf(BusinessRuleException.class);
        verify(administration, never()).delete(any());
    }

    @Test
    void endsTheSessionsOfADeactivatedUser() {
        when(administration.findById(OTHER)).thenReturn(Optional.of(
                new UserAccount(OTHER, "Ana", "ana@exemplo.com", false, false, false, Instant.now())));

        service.update(ADMIN, OTHER, new UserData("Ana", "ana@exemplo.com", false, false, false, null));

        verify(refreshTokens).revokeAll(any(), any());
    }

    @Test
    void importsNothingWhenALineIsWrong() {
        when(spreadsheet.read(any())).thenReturn(List.of(
                row(2, "Bia", "bia@exemplo.com", null),
                row(3, "Caio", "sem-arroba", null),
                row(4, "Bia", "BIA@exemplo.com", null),
                row(5, "Davi", "davi@exemplo.com", "curta")));

        assertThatThrownBy(() -> service.importFile(ADMIN, new byte[1]))
                .isInstanceOfSatisfying(ImportRejectedException.class, rejected -> assertThat(rejected.problems())
                        .extracting("line", "reason")
                        .containsExactly(tuple(3, "INVALID_EMAIL"), tuple(4, "DUPLICATE_EMAIL"),
                                tuple(5, "INVALID_PASSWORD")));
        verify(administration, never()).insert(any(), any());
    }

    @Test
    void generatesAPasswordForNewUsersAndIgnoresTheOwnLine() {
        when(spreadsheet.read(any())).thenReturn(List.of(
                row(2, "Chefe", "chefe@exemplo.com", null), row(3, "Bia", "bia@exemplo.com", null)));

        var result = service.importFile(ADMIN, new byte[1]);

        assertThat(result.created()).isEqualTo(1);
        assertThat(result.ignored()).isEqualTo(1);
        assertThat(result.passwords()).singleElement()
                .satisfies(generated -> assertThat(generated.password()).hasSize(16));
    }

    private static UserRow row(int line, String name, String email, String password) {
        return new UserRow(line, new UserData(name, email, false, false, true, password));
    }
}
