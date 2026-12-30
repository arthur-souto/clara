package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.identity.application.port.in.CreateFirstUserUseCase;
import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class CreateFirstUserService implements CreateFirstUserUseCase {

    static final int MIN_PASSWORD = 12;
    /** BCrypt ignores what comes after this. */
    static final int MAX_PASSWORD_BYTES = 72;

    private final UserRepository users;
    private final PasswordHasher hasher;

    public CreateFirstUserService(UserRepository users, PasswordHasher hasher) {
        this.users = users;
        this.hasher = hasher;
    }

    @Override
    public boolean createIfNone(String name, String email, String password) {
        if (!users.isEmpty()) {
            return false;
        }
        requireValidPassword(password);
        users.add(name, email.strip().toLowerCase(Locale.ROOT), hasher.hash(password));
        return true;
    }

    static void requireValidPassword(String password) {
        if (password.length() < MIN_PASSWORD
                || password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new BusinessRuleException("The password must have at least " + MIN_PASSWORD
                    + " characters and at most " + MAX_PASSWORD_BYTES + " bytes");
        }
    }
}
