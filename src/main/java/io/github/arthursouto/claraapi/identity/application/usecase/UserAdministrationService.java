package io.github.arthursouto.claraapi.identity.application.usecase;

import io.github.arthursouto.claraapi.shared.domain.model.PageResult;
import io.github.arthursouto.claraapi.shared.domain.model.PageQuery;
import io.github.arthursouto.claraapi.identity.application.port.in.ManageUsersUseCase;
import io.github.arthursouto.claraapi.identity.application.port.out.PasswordHasher;
import io.github.arthursouto.claraapi.identity.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.identity.application.port.out.RefreshTokenStore;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserAdministration;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.identity.application.port.out.UserSpreadsheet;
import io.github.arthursouto.claraapi.shared.domain.exceptions.BusinessRuleException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ConflictException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException.Problem;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import io.github.arthursouto.claraapi.identity.domain.model.ImportResult;
import io.github.arthursouto.claraapi.identity.domain.model.ImportResult.GeneratedPassword;
import io.github.arthursouto.claraapi.identity.domain.model.StoredPhoto;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import io.github.arthursouto.claraapi.identity.domain.model.UserAccount;
import io.github.arthursouto.claraapi.identity.domain.model.UserData;
import io.github.arthursouto.claraapi.identity.domain.model.UserRow;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class UserAdministrationService implements ManageUsersUseCase {

    static final int MAX_ROWS = 200;
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final UserRepository users;
    private final UserAdministration administration;
    private final UserSpreadsheet spreadsheet;
    private final PasswordHasher hasher;
    private final RefreshTokenStore refreshTokens;
    private final PhotoStorage photos;
    private final TransactionRunner transaction;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public UserAdministrationService(
            UserRepository users,
            UserAdministration administration,
            UserSpreadsheet spreadsheet,
            PasswordHasher hasher,
            RefreshTokenStore refreshTokens,
            PhotoStorage photos,
            TransactionRunner transaction,
            Clock clock) {
        this.users = users;
        this.administration = administration;
        this.spreadsheet = spreadsheet;
        this.hasher = hasher;
        this.refreshTokens = refreshTokens;
        this.photos = photos;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Override
    public PageResult<UserAccount> list(UUID actor, String text, boolean onlyTest, PageQuery page) {
        requireAdmin(actor);
        return administration.search(text == null ? "" : text.strip(), onlyTest, page);
    }

    @Override
    public UserAccount create(UUID actor, UserData data) {
        return transaction.execute(() -> {
            lockedAdmin(actor);
            UserData clean = normalize(data);
            String problem = problem(clean, true);
            if (problem != null) {
                throw new BusinessRuleException(problem);
            }
            requireFree(clean.email(), null);
            return account(administration.insert(clean, hasher.hash(clean.password())));
        });
    }

    @Override
    public UserAccount update(UUID actor, UUID id, UserData data) {
        return transaction.execute(() -> {
            lockedAdmin(actor);
            requireSomeoneElse(actor, id);
            User current = user(id);
            UserData clean = normalize(data);
            String problem = problem(clean, false);
            if (problem != null) {
                throw new BusinessRuleException(problem);
            }
            requireFree(clean.email(), current);
            apply(current, clean);
            return account(id);
        });
    }

    @Override
    public void delete(UUID actor, UUID id) {
        Optional<StoredPhoto> photo = transaction.execute(() -> {
            lockedAdmin(actor);
            requireSomeoneElse(actor, id);
            user(id);
            Optional<StoredPhoto> stored = users.findPhoto(id);
            // The sessions go with the account.
            administration.delete(id);
            return stored;
        });
        // Only after the commit: a rollback must not leave the account without its photo.
        photo.ifPresent(stored -> photos.discard(stored.key()));
    }

    @Override
    public byte[] export(UUID actor) {
        requireAdmin(actor);
        return spreadsheet.write(administration.list());
    }

    /** All or nothing. Creates by e-mail, updates who already exists and never deletes. */
    @Override
    public ImportResult importFile(UUID actor, byte[] file) {
        requireAdmin(actor);
        List<UserRow> rows = spreadsheet.read(file);
        if (rows.size() > MAX_ROWS) {
            throw new ImportRejectedException(0, "TOO_MANY_ROWS");
        }
        return transaction.execute(() -> {
            User me = lockedAdmin(actor);
            List<Problem> problems = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            List<UserData> accepted = new ArrayList<>();
            int ignored = 0;
            for (UserRow row : rows) {
                UserData data = normalize(row.data());
                // The administrator's own account is only changed on their profile.
                if (data.email().equals(me.email())) {
                    ignored++;
                    continue;
                }
                String problem = problem(data, false);
                if (problem == null && !seen.add(data.email())) {
                    problem = "DUPLICATE_EMAIL";
                }
                if (problem != null) {
                    problems.add(new Problem(row.line(), problem));
                }
                accepted.add(data);
            }
            if (!problems.isEmpty()) {
                throw new ImportRejectedException(problems);
            }
            int created = 0;
            List<GeneratedPassword> generated = new ArrayList<>();
            for (UserData data : accepted) {
                Optional<User> existing = users.findByEmail(data.email());
                if (existing.isPresent()) {
                    apply(existing.get(), data);
                    continue;
                }
                String password = data.password();
                if (password == null) {
                    password = randomPassword();
                    generated.add(new GeneratedPassword(data.email(), password));
                }
                administration.insert(data, hasher.hash(password));
                created++;
            }
            return new ImportResult(created, accepted.size() - created, ignored, generated);
        });
    }

    private void apply(User current, UserData data) {
        String hash = data.password() == null ? null : hasher.hash(data.password());
        administration.update(current.id(), data, hash);
        // A new password or a blocked account must not keep sessions open.
        if (hash != null || !data.active()) {
            refreshTokens.revokeAll(current.id(), clock.instant());
        }
    }

    private User requireAdmin(UUID actor) {
        return Administrators.require(users, actor);
    }

    /** Locks first, so that two administrators cannot remove each other at the same time. */
    private User lockedAdmin(UUID actor) {
        administration.lockAdministrators();
        return requireAdmin(actor);
    }

    /** Keeping your own account out of reach also guarantees that an administrator remains. */
    private static void requireSomeoneElse(UUID actor, UUID id) {
        if (actor.equals(id)) {
            throw new BusinessRuleException("Change your own account on your profile");
        }
    }

    private void requireFree(String email, User owner) {
        boolean taken = users.findByEmail(email)
                .filter(found -> owner == null || !found.id().equals(owner.id()))
                .isPresent();
        if (taken) {
            throw new ConflictException("This e-mail is already in use");
        }
    }

    private User user(UUID id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UserAccount account(UUID id) {
        return administration.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private static UserData normalize(UserData data) {
        String password = data.password() == null || data.password().isEmpty() ? null : data.password();
        return new UserData(data.name().strip(), data.email().strip().toLowerCase(Locale.ROOT),
                data.admin(), data.testUser(), data.active(), password);
    }

    private static String problem(UserData data, boolean passwordRequired) {
        if (data.name().isEmpty() || data.name().length() > 120) {
            return "INVALID_NAME";
        }
        if (data.email().length() > 254 || !EMAIL.matcher(data.email()).matches()) {
            return "INVALID_EMAIL";
        }
        if (data.password() == null) {
            return passwordRequired ? "INVALID_PASSWORD" : null;
        }
        boolean fits = data.password().length() >= CreateFirstUserService.MIN_PASSWORD
                && data.password().getBytes(StandardCharsets.UTF_8).length <= CreateFirstUserService.MAX_PASSWORD_BYTES;
        return fits ? null : "INVALID_PASSWORD";
    }

    private String randomPassword() {
        return random.ints(16, 0, ALPHABET.length())
                .mapToObj(index -> String.valueOf(ALPHABET.charAt(index)))
                .collect(Collectors.joining());
    }
}
