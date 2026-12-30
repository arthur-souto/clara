package io.github.arthursouto.claraapi.scheduling.application.usecase;

import io.github.arthursouto.claraapi.scheduling.application.port.out.InstallationRegistry;
import io.github.arthursouto.claraapi.shared.application.port.out.TransactionRunner;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ForbiddenException;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import io.github.arthursouto.claraapi.scheduling.domain.model.InstallationImportResult;
import io.github.arthursouto.claraapi.scheduling.domain.model.NewInstallation;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import io.github.arthursouto.claraapi.identity.domain.model.User;
import io.github.arthursouto.claraapi.scheduling.infrastructure.adapter.out.spreadsheet.ExcelInstallationSpreadsheet;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ImportInstallationsServiceTest {

    private static final UUID ADMIN = UUID.randomUUID();

    private final UserRepository users = mock(UserRepository.class);
    private final InstallationRegistry registry = mock(InstallationRegistry.class);
    private final TransactionRunner transaction = new TransactionRunner() {
        @Override
        public <T> T execute(Supplier<T> work) {
            return work.get();
        }
    };
    private final ImportInstallationsService service = new ImportInstallationsService(users, registry,
            new ExcelInstallationSpreadsheet(), transaction,
            Clock.fixed(Instant.parse("2026-12-29T12:00:00Z"), ZoneOffset.UTC));

    @BeforeEach
    void anAdministrator() {
        when(users.findById(ADMIN))
                .thenReturn(Optional.of(new User(ADMIN, "Ana", "ana@exemplo.com", "hash", true, false, true)));
    }

    @Test
    void registersTypedAndDateCellsAndSkipsWhatExists() throws IOException {
        when(registry.isRegistered("51 2", LocalDate.of(2027, 1, 5), Shift.AFTERNOON)).thenReturn(true);

        InstallationImportResult result = service.importFile(ADMIN, file(
                new Object[] {"Maria", 51999990000d, "Rua A", LocalDate.of(2027, 2, 3), "manhã"},
                new Object[] {"João", "51 2", "Rua B", "5/1/2027", "Tarde"}));

        assertThat(result).isEqualTo(new InstallationImportResult(1, 1));
        verify(registry).register(eq(new NewInstallation(
                "Maria", "51999990000", "Rua A", LocalDate.of(2027, 2, 3), Shift.MORNING)), any());
    }

    @Test
    void importsNothingWhenAnyLineIsWrong() throws IOException {
        byte[] file = file(
                new Object[] {"Maria", "1", "Rua A", "05/01/2027", "manhã"},
                new Object[] {"Maria", "1", "Rua A", "05/01/2027", "manhã"},
                new Object[] {"Outra", "1", "Rua A", "06/01/2027", "manhã"},
                new Object[] {"João", "2", "Rua B", "31/02/2027", "tarde"},
                new Object[] {"João", "3", "Rua B", "28/12/2026", "tarde"},
                new Object[] {"João", "4", "Rua B", "05/01/2027", "noite"});

        assertThatThrownBy(() -> service.importFile(ADMIN, file))
                .isInstanceOfSatisfying(ImportRejectedException.class, rejected -> assertThat(rejected.problems())
                        .extracting(ImportRejectedException.Problem::reason)
                        .containsExactly("DUPLICATE_ROW", "CONFLICTING_CUSTOMER", "INVALID_DATE", "PAST_DATE",
                                "INVALID_SHIFT"));
        verify(registry, never()).register(any(), any());
    }

    @Test
    void onlyAdministratorsImport() {
        assertThatThrownBy(() -> service.importFile(UUID.randomUUID(), new byte[0]))
                .isInstanceOf(ForbiddenException.class);
    }

    private static byte[] file(Object[]... rows) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet();
            CellStyle day = workbook.createCellStyle();
            day.setDataFormat((short) 14);
            List<Object[]> all = new java.util.ArrayList<>();
            all.add(new Object[] {"Nome", "Telefone", "Endereço", "Data", "Turno"});
            all.addAll(List.of(rows));
            for (int i = 0; i < all.size(); i++) {
                Row row = sheet.createRow(i);
                for (int j = 0; j < all.get(i).length; j++) {
                    Object value = all.get(i)[j];
                    if (value instanceof LocalDate date) {
                        row.createCell(j).setCellValue(date);
                        row.getCell(j).setCellStyle(day);
                    } else if (value instanceof Double number) {
                        row.createCell(j).setCellValue(number);
                    } else {
                        row.createCell(j).setCellValue((String) value);
                    }
                }
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }
}
