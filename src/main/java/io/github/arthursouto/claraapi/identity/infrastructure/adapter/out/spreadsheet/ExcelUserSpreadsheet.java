package io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.spreadsheet;

import io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.spreadsheet.Sheets;
import io.github.arthursouto.claraapi.identity.application.port.out.UserSpreadsheet;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException.Problem;
import io.github.arthursouto.claraapi.identity.domain.model.UserAccount;
import io.github.arthursouto.claraapi.identity.domain.model.UserData;
import io.github.arthursouto.claraapi.identity.domain.model.UserRow;
import java.util.ArrayList;
import java.util.List;

/** One sheet of users. The exported file, once edited, is what the import reads. */
public class ExcelUserSpreadsheet implements UserSpreadsheet {

    private static final String NAME = "Nome";
    private static final String EMAIL = "E-mail";
    private static final String ADMIN = "Administrador";
    private static final String TEST = "Teste";
    private static final String ACTIVE = "Ativo";
    private static final String PASSWORD = "Senha";
    private static final List<String> HEADERS = List.of(NAME, EMAIL, ADMIN, TEST, ACTIVE, PASSWORD);

    @Override
    public byte[] write(List<UserAccount> users) {
        // The password column stays empty: there is nothing to show.
        return Sheets.write("Usuários", HEADERS, users.stream()
                .map(user -> List.of(user.name(), user.email(), Sheets.answer(user.admin()),
                        Sheets.answer(user.testUser()), Sheets.answer(user.active()), ""))
                .toList());
    }

    @Override
    public List<UserRow> read(byte[] file) {
        List<UserRow> rows = new ArrayList<>();
        List<Problem> problems = new ArrayList<>();
        for (Sheets.Line line : Sheets.read(file, HEADERS, List.of(NAME, EMAIL))) {
            Boolean admin = Sheets.flag(line.value().apply(ADMIN), false);
            Boolean test = Sheets.flag(line.value().apply(TEST), false);
            Boolean active = Sheets.flag(line.value().apply(ACTIVE), true);
            if (admin == null || test == null || active == null) {
                problems.add(new Problem(line.number(), "INVALID_FLAG"));
                continue;
            }
            rows.add(new UserRow(line.number(), new UserData(line.value().apply(NAME), line.value().apply(EMAIL),
                    admin, test, active, line.value().apply(PASSWORD))));
        }
        if (!problems.isEmpty()) {
            throw new ImportRejectedException(problems);
        }
        return rows;
    }
}
