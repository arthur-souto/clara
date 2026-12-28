package io.github.arthursouto.claraapi.application.usecase;

import io.github.arthursouto.claraapi.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.domain.model.ProfilePhoto;
import io.github.arthursouto.claraapi.domain.model.StoredPhoto;
import io.github.arthursouto.claraapi.domain.exceptions.StorageUnavailableException;
import io.github.arthursouto.claraapi.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProfileServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final PasswordHasher hasher = mock(PasswordHasher.class);
    private final PhotoStorage photos = mock(PhotoStorage.class);
    private final ProfileService service = new ProfileService(users, hasher, photos);

    @BeforeEach
    void anExistingUser() {
        when(users.findById(7)).thenReturn(Optional.of(new User(7, "Ana", "ana@exemplo.com", "hash")));
        when(hasher.matches("certa", "hash")).thenReturn(true);
    }

    @Test
    void changesTheNameWithoutAPassword() {
        service.update(7, " Ana Souza ", "ANA@exemplo.com", null);

        verify(users).update(7, "Ana Souza", "ana@exemplo.com");
    }

    @Test
    void changingTheEmailNeedsTheRightPassword() {
        assertThatThrownBy(() -> service.update(7, "Ana", "nova@exemplo.com", null))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.update(7, "Ana", "nova@exemplo.com", "errada"))
                .isInstanceOf(BusinessRuleException.class);
        verify(users, never()).update(anyLong(), any(), any());

        service.update(7, "Ana", "nova@exemplo.com", "certa");
        verify(users).update(7, "Ana", "nova@exemplo.com");
    }

    @Test
    void refusesAnEmailOfSomeoneElse() {
        when(users.findByEmail("bia@exemplo.com"))
                .thenReturn(Optional.of(new User(8, "Bia", "bia@exemplo.com", "x")));

        assertThatThrownBy(() -> service.update(7, "Ana", "bia@exemplo.com", "certa"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void acceptsOnlySmallImages() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0};
        assertThat(ProfilePhoto.of(jpeg).contentType()).isEqualTo("image/jpeg");

        assertThatThrownBy(() -> service.changePhoto(7, "<svg onload=alert(1)>".getBytes()))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> service.changePhoto(7, new byte[ProfilePhoto.MAX_BYTES + 1]))
                .isInstanceOf(BusinessRuleException.class);
        verify(photos, never()).put(any(), any());
    }

    @Test
    void replacesThePhotoAndOnlyThenDiscardsTheOldFile() {
        when(users.findPhoto(7)).thenReturn(Optional.of(new StoredPhoto("users/7/old", "image/png")));

        service.changePhoto(7, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0});

        InOrder order = inOrder(photos, users);
        order.verify(photos).put(startsWith("users/7/"), any());
        order.verify(users).setPhoto(eq(7L), any());
        order.verify(photos).discard("users/7/old");
    }

    @Test
    void keepsTheOldPhotoWhenTheStorageFails() {
        doThrow(new StorageUnavailableException()).when(photos).put(any(), any());

        assertThatThrownBy(() -> service.changePhoto(7, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0}))
                .isInstanceOf(StorageUnavailableException.class);
        verify(users, never()).setPhoto(anyLong(), any());
        verify(photos, never()).discard(any());
    }
}
