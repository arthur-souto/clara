package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.identity.domain.model.ProfilePhoto;
import io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto;
import io.github.arthursouto.claraapi.shared.domain.exceptions.StorageUnavailableException;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfileServiceTest {

    private static final UUID ANA_ID = UUID.fromString("0b7c2f4e-9a51-4d0e-8a3f-2f6f1c9d7a11");

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordHasher hasher = mock(PasswordHasher.class);
    private final PhotoStorage photos = mock(PhotoStorage.class);
    private final RefreshTokenStore refreshTokens = mock(RefreshTokenStore.class);
    private final TransactionRunner transaction = new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC);
    private final ProfileService service =
            new ProfileService(users, hasher, photos, refreshTokens, transaction, clock);

    @BeforeEach
    void anExistingUser() {
        when(users.findById(ANA_ID)).thenReturn(Optional.of(new User(ANA_ID, "Ana", "ana@exemplo.com", "hash")));
        when(hasher.matches("certa", "hash")).thenReturn(true);
    }

    @Test
    void changesTheNameWithoutAPassword() {
        service.update(ANA_ID, " Ana Souza ", "ANA@exemplo.com", null);

        verify(users).update(ANA_ID, "Ana Souza", "ana@exemplo.com");
    }

    @Test
    void changingTheEmailNeedsTheRightPassword() {
        assertThatThrownBy(() -> service.update(ANA_ID, "Ana", "nova@exemplo.com", null))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.update(ANA_ID, "Ana", "nova@exemplo.com", "errada"))
                .isInstanceOf(BusinessRuleException.class);
        verify(users, never()).update(any(), any(), any());

        service.update(ANA_ID, "Ana", "nova@exemplo.com", "certa");
        verify(users).update(ANA_ID, "Ana", "nova@exemplo.com");
    }

    @Test
    void refusesAnEmailOfSomeoneElse() {
        when(users.findByEmail("bia@exemplo.com"))
                .thenReturn(Optional.of(new User(UUID.randomUUID(), "Bia", "bia@exemplo.com", "x")));

        assertThatThrownBy(() -> service.update(ANA_ID, "Ana", "bia@exemplo.com", "certa"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void changesThePasswordAndEndsTheSessions() {
        when(hasher.hash("uma senha nova")).thenReturn("novo hash");

        service.changePassword(ANA_ID, "certa", "uma senha nova");

        verify(users).updatePassword(ANA_ID, "novo hash");
        verify(refreshTokens).revokeAll(ANA_ID, clock.instant());
    }

    @Test
    void keepsThePasswordWhenTheRequestIsRefused() {
        assertThatThrownBy(() -> service.changePassword(ANA_ID, "errada", "uma senha nova"))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.changePassword(ANA_ID, "certa", "curta"))
                .isInstanceOf(BusinessRuleException.class);
        verify(users, never()).updatePassword(any(), any());
        verify(refreshTokens, never()).revokeAll(any(), any());
    }

    @Test
    void acceptsOnlySmallImages() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0};
        assertThat(ProfilePhoto.of(jpeg).contentType()).isEqualTo("image/jpeg");

        assertThatThrownBy(() -> service.changePhoto(ANA_ID, "<svg onload=alert(1)>".getBytes()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.changePhoto(ANA_ID, new byte[ProfilePhoto.MAX_BYTES + 1]))
                .isInstanceOf(BusinessRuleException.class);
        verify(photos, never()).put(any(), any());
    }

    @Test
    void replacesThePhotoAndOnlyThenDiscardsTheOldFile() {
        when(users.findPhoto(ANA_ID)).thenReturn(Optional.of(new StoredPhoto("users/" + ANA_ID + "/old", "image/png")));

        service.changePhoto(ANA_ID, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0});

        InOrder order = inOrder(photos, users);
        order.verify(photos).put(startsWith("users/" + ANA_ID + "/"), any());
        order.verify(users).setPhoto(eq(ANA_ID), any());
        order.verify(photos).discard("users/" + ANA_ID + "/old");
    }

    @Test
    void keepsTheOldPhotoWhenTheStorageFails() {
        doThrow(new StorageUnavailableException()).when(photos).put(any(), any());

        assertThatThrownBy(() -> service.changePhoto(ANA_ID, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}))
                .isInstanceOf(StorageUnavailableException.class);
        verify(users, never()).setPhoto(any(), any());
        verify(photos, never()).discard(any());
    }
}
