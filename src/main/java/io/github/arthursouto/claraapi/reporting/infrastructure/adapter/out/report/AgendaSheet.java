package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFSheet;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** How each day and shift stands, to plan the visits of the technicians. */
final class AgendaSheet {

    private static final Locale PORTUGUESE = Locale.of("pt", "BR");
    private static final String[] TITLES = {
            "Data", "Dia da semana", "Turno", "Agendados", "Confirmados", "Aguardando", "Sem resposta",
            "Reagendar", "Cancelados", "Outros", "% confirmado", "Já reagendados"};

    private record Slot(LocalDate date, Shift shift) {
    }

    private final ReportStyles styles;

    AgendaSheet(ReportStyles styles) {
        this.styles = styles;
    }

    void write(XSSFSheet sheet, String title, String subtitle, List<ReportEntry> entries) {
        Cells.heading(sheet, styles, TITLES.length - 1, title, subtitle);
        for (int column = 0; column < TITLES.length; column++) {
            sheet.setColumnWidth(column, 15 * 256);
            Cells.at(sheet, 3, column, styles.header).setCellValue(TITLES[column]);
        }
        sheet.getRow(3).setHeightInPoints(24);

        List<Slot> slots = entries.stream()
                .map(entry -> new Slot(entry.date(), entry.shift()))
                .distinct()
                .sorted(Comparator.comparing(Slot::date).thenComparing(Slot::shift))
                .toList();
        int row = 4;
        for (Slot slot : slots) {
            List<ReportEntry> all = entries.stream()
                    .filter(entry -> entry.date().equals(slot.date()) && entry.shift() == slot.shift())
                    .toList();
            // What was rescheduled is no longer a visit of this day.
            List<ReportEntry> visits = all.stream().filter(entry -> !entry.replaced()).toList();
            Cells.at(sheet, row, 0, styles.date).setCellValue(slot.date());
            Cells.at(sheet, row, 1, styles.centered)
                    .setCellValue(slot.date().getDayOfWeek().getDisplayName(TextStyle.FULL, PORTUGUESE));
            Cells.at(sheet, row, 2, styles.centered).setCellValue(Labels.of(slot.shift()));
            long confirmed = count(visits, AppointmentOutcome.CONFIRMED);
            long waiting = count(visits, AppointmentOutcome.PENDING);
            long unanswered = count(visits, AppointmentOutcome.NO_ANSWER);
            long reschedule = count(visits, AppointmentOutcome.RESCHEDULE_REQUESTED);
            long cancelled = count(visits, AppointmentOutcome.CANCELLATION_REQUESTED);
            long[] values = {visits.size(), confirmed, waiting, unanswered, reschedule, cancelled,
                    visits.size() - confirmed - waiting - unanswered - reschedule - cancelled};
            for (int index = 0; index < values.length; index++) {
                Cells.at(sheet, row, 3 + index, styles.number).setCellValue(values[index]);
            }
            Cells.at(sheet, row, 10, styles.percent)
                    .setCellValue(visits.isEmpty() ? 0 : (double) confirmed / visits.size());
            Cells.at(sheet, row, 11, styles.number).setCellValue(all.size() - visits.size());
            row++;
        }
        if (!slots.isEmpty()) {
            totals(sheet, row);
            sheet.setAutoFilter(new CellRangeAddress(3, row - 1, 0, TITLES.length - 1));
        }
        sheet.createFreezePane(0, 4);
    }

    // SUBTOTAL adds only the rows left visible by the filter.
    private void totals(XSSFSheet sheet, int row) {
        Cells.merged(sheet, row, 0, 2, styles.totalText).setCellValue("Total");
        for (int column : new int[] {3, 4, 5, 6, 7, 8, 9, 11}) {
            String letter = CellReference.convertNumToColString(column);
            Cells.at(sheet, row, column, styles.total)
                    .setCellFormula("SUBTOTAL(109," + letter + "5:" + letter + row + ")");
        }
        int line = row + 1;
        Cells.at(sheet, row, 10, styles.totalPercent).setCellFormula("IF(D" + line + "=0,0,E" + line + "/D" + line + ")");
    }

    private static long count(List<ReportEntry> entries, AppointmentOutcome outcome) {
        return entries.stream().filter(entry -> entry.outcome() == outcome).count();
    }
}
