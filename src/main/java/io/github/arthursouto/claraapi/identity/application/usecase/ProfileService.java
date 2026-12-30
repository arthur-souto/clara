package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.identity.application.port.in.ProfileUseCase;
import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.identity.domain.model.Profile;
import io.github.arthursouto.claraapi.identity.domain.model.ProfilePhoto;
import io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public class ProfileService implements ProfileUseCase {

    private final UserRepository users;
    private final PasswordHasher hasher;
    private final PhotoStorage photos;

    private final RefreshTokenStore refreshTokens;
    private final TransactionRunner transaction;
    private final Clock clock;

    public ProfileService(UserRepository users, PasswordHasher hasher, PhotoStorage photos,
            RefreshTokenStore refreshTokens, TransactionRunner transaction, Clock clock) {
        this.refreshTokens = refreshTokens;
        this.transaction = transaction;
        this.clock = clock;
        this.photos = photos;
        this.users = users;
        this.hasher = hasher;
    }

    @Override
    public Profile find(UUID userId) {
        User user = user(userId);
        return new Profile(user.id(), user.name(), user.email(), users.findPhoto(userId).isPresent(), user.admin());
    }

    @Override
    public Profile update(UUID userId, String name, String email, String currentPassword) {
        User user = user(userId);
        String newEmail = email.strip().toLowerCase(Locale.ROOT);
        boolean emailChanges = !newEmail.equals(user.email());
        // A password that was sent is always checked, so that no request can pass a wrong one.
        if (currentPassword != null && !hasher.matches(currentPassword, user.passwordHash())) {
            throw new BusinessRuleException("The current password is incorrect");
        }
        if (emailChanges && currentPassword == null) {
            throw new BusinessRuleException("The current password is required to change the e-mail");
        }
        if (emailChanges && users.findByEmail(newEmail).isPresent()) {
            throw new ConflictException("This e-mail is already in use");
        }
        users.update(userId, name.strip(), newEmail);
        return find(userId);
    }

    @Override
    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = user(userId);
        if (!hasher.matches(currentPassword, user.passwordHash())) {
            throw new BusinessRuleException("The current password is incorrect");
        }
        CreateFirstUserService.requireValidPassword(newPassword);
        if (newPassword.equals(currentPassword)) {
            throw new BusinessRuleException("The new password must be different from the current one");
        }
        String hash = hasher.hash(newPassword);
        transaction.execute(() -> {
            users.updatePassword(userId, hash);
            refreshTokens.revokeAll(userId, clock.instant());
            return userId;
        });
    }

    @Override
    public Optional<ProfilePhoto> photo(UUID userId) {
        return users.findPhoto(userId).flatMap(stored -> photos.get(stored.key())
                .map(content -> new ProfilePhoto(stored.contentType(), content)));
    }

    @Override
    public void changePhoto(UUID userId, byte[] content) {
        ProfilePhoto photo = ProfilePhoto.of(content);
        Optional<StoredPhoto> previous = users.findPhoto(userId);
        // A new key each time: the old file is only removed once nothing points to it.
        String key = "users/" + userId + "/" + UUID.randomUUID();
        photos.put(key, photo);
        users.setPhoto(userId, new StoredPhoto(key, photo.contentType()));
        previous.ifPresent(old -> photos.discard(old.key()));
    }

    @Override
    public void removePhoto(UUID userId) {
        users.findPhoto(userId).ifPresent(old -> {
            users.setPhoto(userId, null);
            photos.discard(old.key());
        });
    }

    private User user(UUID id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
