package io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.spreadsheet;

import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.identity.domain.model.UserAccount;
import io.github.arthursouto.claraapi.identity.domain.model.UserData;
import io.github.arthursouto.claraapi.identity.domain.model.UserRow;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExcelUserSpreadsheetTest {

    private final ExcelUserSpreadsheet spreadsheet = new ExcelUserSpreadsheet();

    @Test
    void readsBackWhatItExports() {
        byte[] file = spreadsheet.write(List.of(new UserAccount(
                UUID.randomUUID(), "=1+1", "ana@exemplo.com", true, false, true, Instant.now())));

        assertThat(spreadsheet.read(file)).containsExactly(
                new UserRow(2, new UserData("=1+1", "ana@exemplo.com", true, false, true, "")));
    }

    @Test
    void rejectsWhatIsNotASpreadsheet() {
        assertThatThrownBy(() -> spreadsheet.read("nome;email".getBytes()))
                .isInstanceOf(ImportRejectedException.class);
    }
}
