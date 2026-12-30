package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import io.github.arthursouto.claraapi.scheduling.domain.model.AppointmentOutcome;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFSheet;

import java.time.LocalDate;

/**
 * Indicators and totals that follow the filters. They are formulas over the "Agendamentos" sheet, saved with
 * their results so that viewers that do not calculate still show them.
 */
final class SummarySheet {

    private static final String ALL = "Todos";
    private static final int TABLE_ROW = 9;

    private final XSSFSheet sheet;
    private final ReportStyles styles;

    SummarySheet(XSSFSheet sheet, ReportStyles styles) {
        this.sheet = sheet;
        this.styles = styles;
    }

    void write(String title, String subtitle, java.util.List<ReportEntry> entries) {
        for (int column = 0; column < 7; column++) {
            sheet.setColumnWidth(column, (column == 0 ? 28 : 19) * 256);
        }
        Cells.heading(sheet, styles, 6, title, subtitle);
        filters(entries);
        table(entries.size());
        indicators(entries.size());
    }

    private void filters(java.util.List<ReportEntry> entries) {
        LocalDate first = entries.stream().map(ReportEntry::date).min(LocalDate::compareTo).orElse(null);
        LocalDate last = entries.stream().map(ReportEntry::date).max(LocalDate::compareTo).orElse(null);

        Cells.at(sheet, 3, 0, styles.filterLabel).setCellValue("Filtrar por turno");
        Cells.at(sheet, 3, 1, styles.filterList).setCellValue(ALL);
        Cells.at(sheet, 3, 2, styles.filterLabel).setCellValue("De");
        date(3, 3, first);
        Cells.at(sheet, 3, 4, styles.filterLabel).setCellValue("Até");
        date(3, 5, last);
        sheet.getRow(3).setHeightInPoints(20);

        DataValidationHelper helper = sheet.getDataValidationHelper();
        validate(helper, helper.createExplicitListConstraint(
                new String[] {ALL, Labels.MORNING, Labels.AFTERNOON}), 1);
        DataValidationConstraint anyDate = helper.createDateConstraint(
                DataValidationConstraint.OperatorType.BETWEEN, "DATE(2000,1,1)", "DATE(2100,12,31)", null);
        validate(helper, anyDate, 3);
        validate(helper, anyDate, 5);
    }

    private void date(int row, int column, LocalDate value) {
        XSSFCell cell = Cells.at(sheet, row, column, styles.filterDate);
        if (value != null) {
            cell.setCellValue(value);
        }
    }

    private void validate(DataValidationHelper helper, DataValidationConstraint constraint, int column) {
        DataValidation validation = helper.createValidation(constraint, new CellRangeAddressList(3, 3, column, column));
        validation.setShowErrorBox(true);
        sheet.addValidationData(validation);
    }

    private void table(int count) {
        int lastDataRow = TableSheet.HEADER_ROW + 1 + Math.max(count, 1);
        String dates = column("E", lastDataRow);
        String criteria = criteria(lastDataRow) + "," + counted(lastDataRow);

        Cells.merged(sheet, TABLE_ROW - 1, 0, 2, styles.section).setCellValue("Situação dos agendamentos");
        Cells.at(sheet, TABLE_ROW, 0, styles.headerLeft).setCellValue("Situação");
        Cells.at(sheet, TABLE_ROW, 1, styles.header).setCellValue("Quantidade");
        Cells.at(sheet, TABLE_ROW, 2, styles.header).setCellValue("% do total");

        sheet.getRow(TABLE_ROW).setHeightInPoints(20);

        AppointmentOutcome[] values = AppointmentOutcome.values();
        int totalRow = TABLE_ROW + values.length + 1;
        for (int index = 0; index < values.length; index++) {
            int row = TABLE_ROW + 1 + index;
            Cells.at(sheet, row, 0, styles.text).setCellValue(Labels.of(values[index]));
            Cells.at(sheet, row, 1, styles.number).setCellFormula(
                    "COUNTIFS(" + column("G", lastDataRow) + ",A" + (row + 1) + "," + criteria + ")");
            Cells.at(sheet, row, 2, styles.percent).setCellFormula(ratio("B" + (row + 1), "B" + (totalRow + 1)));
            sheet.getRow(row).setHeightInPoints(18);
        }
        Cells.at(sheet, totalRow, 0, styles.totalText).setCellValue("Total");
        Cells.at(sheet, totalRow, 1, styles.total)
                .setCellFormula("SUM(B" + (TABLE_ROW + 2) + ":B" + totalRow + ")");
        Cells.at(sheet, totalRow, 2, styles.totalPercent).setCellFormula("IF(B" + (totalRow + 1) + "=0,0,1)");
    }

    /** The shift and the period chosen at the top of the sheet. */
    private static String criteria(int lastDataRow) {
        String dates = column("E", lastDataRow);
        return column("F", lastDataRow) + ",IF($B$4=\"" + ALL + "\",\"*\",$B$4),"
                + dates + ",\">=\"&IF(ISBLANK($D$4),0,$D$4),"
                + dates + ",\"<=\"&IF(ISBLANK($F$4),2958465,$F$4)";
    }

    /** Leaves out what was already rescheduled, so that the same installation is not counted twice. */
    private static String counted(int lastDataRow) {
        return column("S", lastDataRow) + ",\"" + Labels.YES + "\"";
    }

    private void indicators(int count) {
        int lastDataRow = TableSheet.HEADER_ROW + 1 + Math.max(count, 1);
        String total = "B" + (TABLE_ROW + AppointmentOutcome.values().length + 2);
        String unanswered = "(" + countOf(AppointmentOutcome.PENDING) + "+" + countOf(AppointmentOutcome.NO_ANSWER) + ")";
        indicator(0, "Agendamentos", total, false);
        indicator(1, "Taxa de resposta", ratio(total + "-" + unanswered, total), true);
        indicator(2, "Taxa de confirmação", ratio(countOf(AppointmentOutcome.CONFIRMED), total), true);
        indicator(3, "Exigem ação", total + "-" + countOf(AppointmentOutcome.CONFIRMED), false);
        // Visits known not to happen before anybody left, the rescheduled ones included.
        indicator(4, "Visitas evitadas", avoided(AppointmentOutcome.CANCELLATION_REQUESTED, lastDataRow)
                + "+" + avoided(AppointmentOutcome.RESCHEDULE_REQUESTED, lastDataRow), false);
        indicator(5, "Sem canal no bot", "COUNTIFS(" + column("Q", lastDataRow) + ",\"" + Labels.NO + "\","
                + criteria(lastDataRow) + "," + counted(lastDataRow) + ")", false);
        indicator(6, "Mudaram após confirmar", "COUNTIFS(" + column("AC", lastDataRow) + ",\"" + Labels.YES + "\","
                + criteria(lastDataRow) + ")", false);
        sheet.getRow(6).setHeightInPoints(34);
    }

    private void indicator(int column, String label, String formula, boolean percent) {
        Cells.at(sheet, 5, column, styles.indicatorLabel).setCellValue(label);
        Cells.at(sheet, 6, column, percent ? styles.indicatorPercent : styles.indicator).setCellFormula(formula);
    }

    private static String avoided(AppointmentOutcome outcome, int lastDataRow) {
        return "COUNTIFS(" + column("G", lastDataRow) + ",\"" + Labels.of(outcome) + "\"," + criteria(lastDataRow) + ")";
    }

    private static String countOf(AppointmentOutcome outcome) {
        return "B" + (TABLE_ROW + 2 + outcome.ordinal());
    }

    private static String ratio(String part, String whole) {
        return "IF(" + whole + "=0,0,(" + part + ")/" + whole + ")";
    }

    private static String column(String letter, int lastRow) {
        return "Agendamentos!$" + letter + "$" + (TableSheet.HEADER_ROW + 2) + ":$" + letter + "$" + lastRow;
    }
}
