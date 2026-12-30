package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import io.github.arthursouto.claraapi.scheduling.domain.model.Checklist;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportTracking;
import io.github.arthursouto.claraapi.scheduling.domain.model.VisitResult;
import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelReportWriterTest {

    private final ExcelReportWriter writer = new ExcelReportWriter("Acme",
            Clock.fixed(Instant.parse("2026-12-27T15:00:00Z"), ZoneId.of("America/Sao_Paulo")));

    @Test
    void writesTheSheetsWithTheCustomerTextAsText() throws IOException {
        try (XSSFWorkbook workbook = read(List.of(entry(AppointmentOutcome.CANCELLATION_REQUESTED, "=1+1\u0001")))) {
            assertThat(workbook).extracting(Sheet::getSheetName)
                    .containsExactly("Resumo", "Ações pendentes", "Agenda", "Agendamentos");

            Row row = workbook.getSheet("Agendamentos").getRow(4);
            assertThat(row.getCell(6).getStringCellValue()).isEqualTo("Pediu cancelamento");
            assertThat(row.getCell(9).getCellType()).isEqualTo(CellType.STRING);
            assertThat(row.getCell(9).getStringCellValue()).startsWith("=1+1");
            assertThat(row.getCell(10).getLocalDateTimeCellValue()).isEqualTo(LocalDateTime.of(2026, 12, 26, 23, 10));

            Row action = workbook.getSheet("Ações pendentes").getRow(4);
            assertThat(action.getCell(0).getStringCellValue()).isEqualTo("Alta");
            assertThat(action.getCell(1).getStringCellValue()).startsWith("Suspender a visita");
        }
    }

    @Test
    void leavesConfirmedAppointmentsOutOfTheThingsToDoAndSummarizesTheDay() throws IOException {
        List<ReportEntry> entries = List.of(
                entry(AppointmentOutcome.CONFIRMED, null), entry(AppointmentOutcome.CONFIRMED, null),
                entry(AppointmentOutcome.PENDING, null));

        try (XSSFWorkbook workbook = read(entries)) {
            assertThat(workbook.getSheet("Ações pendentes").getTables().getFirst().getEndRowIndex()).isEqualTo(4);
            Row slot = workbook.getSheet("Agenda").getRow(4);
            assertThat(slot.getCell(3).getNumericCellValue()).isEqualTo(3);
            assertThat(slot.getCell(4).getNumericCellValue()).isEqualTo(2);

            Sheet summary = workbook.getSheet("Resumo");
            assertThat(summary.getRow(6).getCell(0).getNumericCellValue()).isEqualTo(3);
            assertThat(summary.getRow(6).getCell(3).getNumericCellValue()).isEqualTo(1);

            summary.getRow(3).getCell(1).setCellValue("Tarde");
            workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
            assertThat(summary.getRow(6).getCell(0).getNumericCellValue()).isZero();
        }
    }

    @Test
    void countsARescheduledInstallationOnceAndAsksNothingAboutTheOldOne() throws IOException {
        var old = new ReportEntry(1, "Ana", "1", "Rua 1", LocalDate.of(2026, 12, 29), Shift.MORNING,
                AppointmentOutcome.RESCHEDULE_REQUESTED, LocalDate.of(2027, 1, 8), Shift.MORNING, "Viagem", null,
                new ReportTracking(null, 2L, null, null, true, false, null, null, Checklist.NONE, 0, false));
        var replacement = new ReportEntry(2, "Ana", "1", "Rua 1", LocalDate.of(2027, 1, 8), Shift.MORNING,
                AppointmentOutcome.CONFIRMED, null, null, null, null,
                new ReportTracking(1L, null, null, null, false, false, VisitResult.CUSTOMER_ABSENT, null, Checklist.NONE, 0, false));

        try (XSSFWorkbook workbook = read(List.of(old, replacement))) {
            Sheet summary = workbook.getSheet("Resumo");
            assertThat(summary.getRow(6).getCell(0).getNumericCellValue()).isEqualTo(1);
            assertThat(summary.getRow(6).getCell(2).getNumericCellValue()).isEqualTo(1);
            assertThat(summary.getRow(6).getCell(4).getNumericCellValue()).isEqualTo(1);
            assertThat(summary.getRow(6).getCell(5).getNumericCellValue()).isEqualTo(1);

            Row first = workbook.getSheet("Agendamentos").getRow(4);
            assertThat(first.getCell(12).getNumericCellValue()).isEqualTo(2);
            assertThat(first.getCell(15).getStringCellValue()).isEqualTo("Não vá");
            assertThat(first.getCell(18).getStringCellValue()).isEqualTo("Não");
            assertThat(workbook.getSheet("Agendamentos").getRow(5).getCell(19).getStringCellValue())
                    .isEqualTo("Perdida: cliente ausente");

            Row slot = workbook.getSheet("Agenda").getRow(4);
            assertThat(slot.getCell(3).getNumericCellValue()).isZero();
            assertThat(slot.getCell(11).getNumericCellValue()).isEqualTo(1);
            assertThat(workbook.getSheet("Ações pendentes").getRow(4).getCell(0).getStringCellValue()).isEmpty();
        }
    }

    @Test
    void writesAnEmptyReport() throws IOException {
        try (XSSFWorkbook workbook = read(List.of())) {
            assertThat(workbook.getSheet("Resumo").getRow(6).getCell(0).getNumericCellValue()).isZero();
        }
    }

    private XSSFWorkbook read(List<ReportEntry> entries) throws IOException {
        byte[] file = writer.write(entries, new ReportFilter(null, null, null));
        return new XSSFWorkbook(new ByteArrayInputStream(file));
    }

    private static ReportEntry entry(AppointmentOutcome outcome, String reason) {
        return new ReportEntry(1, "Ana", "+5500000000000", "Rua 1", LocalDate.of(2026, 12, 29), Shift.MORNING,
                outcome, null, null, reason, Instant.parse("2026-12-27T02:10:00Z"));
    }
}
