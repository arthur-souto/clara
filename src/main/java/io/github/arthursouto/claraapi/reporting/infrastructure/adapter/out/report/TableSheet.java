package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import io.github.arthursouto.claraapi.scheduling.domain.model.FollowUp;
import io.github.arthursouto.claraapi.scheduling.domain.model.ReportEntry;
import org.apache.poi.ss.SpreadsheetVersion;
import org.apache.poi.ss.util.AreaReference;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFTable;
import org.openxmlformats.schemas.spreadsheetml.x2006.main.CTTableStyleInfo;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** An Excel table under the heading, which brings filtering and sorting on every column. */
final class TableSheet {

    static final int HEADER_ROW = 3;

    private final ReportStyles styles;
    private final ZoneId zone;

    TableSheet(ReportStyles styles, ZoneId zone) {
        this.styles = styles;
        this.zone = zone;
    }

    void write(XSSFSheet sheet, String tableName, String title, String subtitle,
            List<Columns.Column> columns, List<ReportEntry> entries) {
        int last = columns.size() - 1;
        Cells.heading(sheet, styles, last, title, subtitle);

        // An Excel table needs at least one row, even an empty one.
        int lastRow = HEADER_ROW + Math.max(entries.size(), 1);
        for (int column = 0; column < columns.size(); column++) {
            sheet.setColumnWidth(column, columns.get(column).width() * 256);
            Cells.at(sheet, HEADER_ROW, column, styles.headerLeft).setCellValue(columns.get(column).title());
        }
        sheet.getRow(HEADER_ROW).setHeightInPoints(24);
        for (int line = 0; line < lastRow - HEADER_ROW; line++) {
            ReportEntry entry = line < entries.size() ? entries.get(line) : null;
            for (int column = 0; column < columns.size(); column++) {
                write(sheet, HEADER_ROW + 1 + line, column, columns.get(column), entry);
            }
        }

        table(sheet, tableName, new CellRangeAddress(HEADER_ROW, lastRow, 0, last));
        sheet.createFreezePane(0, HEADER_ROW + 1);
        sheet.setRepeatingRows(new CellRangeAddress(HEADER_ROW, HEADER_ROW, -1, -1));
    }

    private static void table(XSSFSheet sheet, String name, CellRangeAddress range) {
        String area = new CellReference(range.getFirstRow(), range.getFirstColumn()).formatAsString() + ":"
                + new CellReference(range.getLastRow(), range.getLastColumn()).formatAsString();
        XSSFTable table = sheet.createTable(new AreaReference(area, SpreadsheetVersion.EXCEL2007));
        table.setName(name);
        table.setDisplayName(name);
        table.getCTTable().addNewAutoFilter().setRef(area);
        CTTableStyleInfo style = table.getCTTable().addNewTableStyleInfo();
        style.setName("TableStyleLight1");
        style.setShowRowStripes(false);
    }

    // Text is always written as a text cell, so what the customer typed is never run as a formula.
    private void write(XSSFSheet sheet, int row, int column, Columns.Column definition, ReportEntry entry) {
        Object value = entry == null ? null : definition.value().apply(entry);
        XSSFCell cell = Cells.at(sheet, row, column, switch (definition.kind()) {
            case NUMBER -> styles.number;
            case TEXT -> styles.text;
            case LONG_TEXT -> styles.longText;
            case CENTERED -> styles.centered;
            case PRIORITY -> value == FollowUp.Priority.HIGH ? styles.urgent : styles.centered;
            case DATE -> styles.date;
            case DATE_TIME -> styles.dateTime;
        });
        switch (value) {
            case null -> { }
            case Long number -> cell.setCellValue(number);
            case LocalDate date -> cell.setCellValue(date);
            case Instant instant -> cell.setCellValue(LocalDateTime.ofInstant(instant, zone));
            case FollowUp.Priority priority -> cell.setCellValue(Labels.of(priority));
            default -> cell.setCellValue(value.toString());
        }
    }
}
