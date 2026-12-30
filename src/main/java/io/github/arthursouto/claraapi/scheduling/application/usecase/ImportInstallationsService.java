package io.github.arthursouto.claraapi.scheduling.application.usecase;

import io.github.arthursouto.claraapi.identity.application.usecase.Administrators;
import io.github.arthursouto.claraapi.scheduling.application.port.in.ImportInstallationsUseCase;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationSpreadsheet;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException.Problem;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationImportResult;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationRow;
import io.github.arthursouto.claraapi.scheduling.domain.model.InvitationCode;
import io.github.arthursouto.claraapi.scheduling.domain.model.NewInstallation;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

public class ImportInstallationsService implements ImportInstallationsUseCase {

    static final int MAX_ROWS = 500;
    private static final DateTimeFormatter TYPED_DATE =
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private record Visit(String phone, LocalDate date, Shift shift) {
    }

    private final UserRepository users;
    private final InstallationRegistry registry;
    private final InstallationSpreadsheet spreadsheet;
    private final TransactionRunner transaction;
    private final Clock clock;

    public ImportInstallationsService(UserRepository users, InstallationRegistry registry,
            InstallationSpreadsheet spreadsheet, TransactionRunner transaction, Clock clock) {
        this.users = users;
        this.registry = registry;
        this.spreadsheet = spreadsheet;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Override
    public byte[] template(UUID actor) {
        Administrators.require(users, actor);
        return spreadsheet.template();
    }

    /** All or nothing. A visit already registered for that phone, day and shift is left as it is. */
    @Override
    public InstallationImportResult importFile(UUID actor, byte[] file) {
        Administrators.require(users, actor);
        List<NewInstallation> accepted = accept(spreadsheet.read(file));
        return transaction.execute(() -> {
            int created = 0;
            for (NewInstallation installation : accepted) {
                if (!registry.isRegistered(installation.phone(), installation.date(), installation.shift())) {
                    registry.register(installation, InvitationCode.random());
                    created++;
                }
            }
            return new InstallationImportResult(created, accepted.size() - created);
        });
    }

    @Override
    public byte[] invitations(UUID actor, Function<InvitationCode, String> link) {
        Administrators.require(users, actor);
        return spreadsheet.writeInvitations(
                registry.pendingInvitations(LocalDate.now(clock)), pending -> link.apply(pending.code()));
    }

    private List<NewInstallation> accept(List<InstallationRow> rows) {
        if (rows.isEmpty()) {
            throw new ImportRejectedException(0, "EMPTY_FILE");
        }
        if (rows.size() > MAX_ROWS) {
            throw new ImportRejectedException(0, "TOO_MANY_ROWS");
        }
        LocalDate today = LocalDate.now(clock);
        List<Problem> problems = new ArrayList<>();
        List<NewInstallation> accepted = new ArrayList<>();
        Set<Visit> visits = new HashSet<>();
        Map<String, List<String>> customers = new HashMap<>();
        for (InstallationRow row : rows) {
            String name = row.name().strip();
            String phone = row.phone().strip();
            String address = row.address().strip();
            LocalDate date = date(row.date().strip());
            Shift shift = shift(row.shift().strip());
            String problem = null;
            // The same limits as the registration of one installation.
            if (name.isEmpty() || name.length() > 120) {
                problem = "INVALID_NAME";
            } else if (phone.isEmpty() || phone.length() > 20) {
                problem = "INVALID_PHONE";
            } else if (address.isEmpty() || address.length() > 255) {
                problem = "INVALID_ADDRESS";
            } else if (date == null) {
                problem = "INVALID_DATE";
            } else if (date.isBefore(today)) {
                problem = "PAST_DATE";
            } else if (shift == null) {
                problem = "INVALID_SHIFT";
            } else if (!customers.computeIfAbsent(phone, key -> List.of(name, address))
                    .equals(List.of(name, address))) {
                problem = "CONFLICTING_CUSTOMER";
            } else if (!visits.add(new Visit(phone, date, shift))) {
                problem = "DUPLICATE_ROW";
            }
            if (problem != null) {
                problems.add(new Problem(row.line(), problem));
            } else {
                accepted.add(new NewInstallation(name, phone, address, date, shift));
            }
        }
        if (!problems.isEmpty()) {
            throw new ImportRejectedException(problems);
        }
        return accepted;
    }

    private static LocalDate date(String text) {
        try {
            LocalDate date = text.contains("/") ? LocalDate.parse(text, TYPED_DATE) : LocalDate.parse(text);
            return date.getYear() < 2000 || date.getYear() > 2100 ? null : date;
        } catch (DateTimeParseException exception) {
            return null;
        }
    }

    private static Shift shift(String text) {
        return switch (text.toLowerCase(Locale.ROOT)) {
            case "manhã", "manha" -> Shift.MORNING;
            case "tarde" -> Shift.AFTERNOON;
            default -> null;
        };
    }
}
