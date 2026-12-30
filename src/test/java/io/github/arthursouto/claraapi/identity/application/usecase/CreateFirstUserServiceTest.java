package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateFirstUserServiceTest {

    private final List<String> stored = new ArrayList<>();
    private final UserRepository users = new UserRepository() {
        @Override
        public void updatePassword(UUID id, String passwordHash) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void update(UUID id, String name, String email) {
            throw new UnsupportedOperationException();
        }

        @Override
        public java.util.Optional<io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto> findPhoto(UUID id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void setPhoto(UUID id, io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto photo) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<User> findByEmail(String email) {
            return Optional.empty();
        }

        @Override
        public Optional<User> findById(UUID id) {
            return Optional.empty();
        }

        @Override
        public boolean isEmpty() {
            return stored.isEmpty();
        }

        @Override
        public void add(String name, String email, String passwordHash) {
            stored.add(email + " " + passwordHash);
        }
    };
    private final CreateFirstUserService service = new CreateFirstUserService(users, new PasswordHasher() {
        @Override
        public String hash(String password) {
            return "hashed";
        }

        @Override
        public boolean matches(String password, String hash) {
            return false;
        }
    });

    @Test
    void createsOnlyTheFirstUserAndNeverStoresThePassword() {
        assertThat(service.createIfNone("Ana", " Ana@Exemplo.com ", "uma-senha-longa")).isTrue();
        assertThat(service.createIfNone("Bia", "bia@exemplo.com", "outra-senha-longa")).isFalse();
        assertThat(stored).containsExactly("ana@exemplo.com hashed");
    }

    @Test
    void refusesAShortPassword() {
        assertThatThrownBy(() -> service.createIfNone("Ana", "ana@exemplo.com", "curta"))
                .isInstanceOf(BusinessRuleException.class);
        assertThat(stored).isEmpty();
    }
}
