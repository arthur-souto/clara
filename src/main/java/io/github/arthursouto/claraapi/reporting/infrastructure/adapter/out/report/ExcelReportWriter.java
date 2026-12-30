package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import java.util.stream.Collectors;
import io.github.arthursouto.claraapi.reporting.application.port.out.ReportWriter;
import io.github.arthursouto.claraapi.scheduling.domain.model.FollowUp;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportFilter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** A summary, the list of things to do, the agenda by day and shift, and every appointment. */
public class ExcelReportWriter implements ReportWriter {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final String companyName;
    private final Clock clock;

    /** The zone of the clock is the one used to show the times. */
    public ExcelReportWriter(String companyName, Clock clock) {
        this.companyName = companyName;
        this.clock = clock;
    }

    // One at a time: each report takes a lot of memory while it is being built.
    @Override
    public synchronized byte[] write(List<ReportEntry> entries, ReportFilter filter) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ReportStyles styles = new ReportStyles(workbook);
            LocalDateTime now = LocalDateTime.now(clock);
            String subtitle = "Período: " + period(filter.from(), filter.to())
                    + describe(filter)
                    + " | Gerado em " + now.format(DATE_TIME);

            XSSFSheet summary = workbook.createSheet("Resumo");
            XSSFSheet actions = workbook.createSheet("Ações pendentes");
            XSSFSheet agenda = workbook.createSheet("Agenda");
            TableSheet tables = new TableSheet(styles, clock.getZone());
            tables.write(workbook.createSheet("Agendamentos"), "Agendamentos",
                    companyName + " - Todos os agendamentos", subtitle, Columns.ALL, entries);
            tables.write(actions, "Acoes", companyName + " - Ações pendentes", subtitle,
                    Columns.followUps(now.toLocalDate()), toDo(entries, now.toLocalDate()));
            new AgendaSheet(styles).write(agenda, companyName + " - Agenda por data e turno", subtitle, entries);
            new SummarySheet(summary, styles)
                    .write(companyName + " - Confirmação de instalações", subtitle, entries);

            workbook.getCreationHelper().createFormulaEvaluator().evaluateAll();
            workbook.setForceFormulaRecalculation(true);
            workbook.write(bytes);
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** The appointments with something left to do, the most urgent and the nearest first. */
    private static List<ReportEntry> toDo(List<ReportEntry> entries, LocalDate today) {
        return entries.stream()
                .filter(entry -> !entry.replaced() && followUp(entry, today).isPresent())
                .sorted(Comparator
                        .<ReportEntry, FollowUp.Priority>comparing(
                                entry -> followUp(entry, today).orElseThrow().priority())
                        .thenComparing(ReportEntry::date)
                        .thenComparing(ReportEntry::shift))
                .toList();
    }

    private static Optional<FollowUp> followUp(ReportEntry entry, LocalDate today) {
        return entry.followUp(today);
    }

    /** The filters besides the period, so that the file says what was left out. */
    private static String describe(ReportFilter filter) {
        StringBuilder text = new StringBuilder();
        if (!filter.outcomes().isEmpty()) {
            text.append(" | Somente: ")
                    .append(filter.outcomes().stream().sorted().map(Labels::of).collect(Collectors.joining(", ")));
        }
        if (filter.shift() != null) {
            text.append(" | Turno: ").append(Labels.of(filter.shift()));
        }
        if (!filter.text().isEmpty()) {
            text.append(" | Busca: ").append(filter.text());
        }
        if (filter.linked() != null) {
            text.append(filter.linked() ? " | Com canal vinculado" : " | Sem canal vinculado");
        }
        if (filter.testCustomer() != null) {
            text.append(filter.testCustomer() ? " | Só clientes de teste" : " | Sem clientes de teste");
        }
        if (filter.hideReplaced()) {
            text.append(" | Sem os já reagendados");
        }
        return text.toString();
    }

    private static String period(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return "todos os agendamentos";
        }
        if (from == null) {
            return "até " + to.format(DATE);
        }
        return to == null ? "a partir de " + from.format(DATE) : from.format(DATE) + " a " + to.format(DATE);
    }
}
