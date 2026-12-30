package io.github.arthursouto.claraapi.shared.infrastructure.adapter.out.spreadsheet;

import io.github.arthursouto.claraapi.shared.domain.exceptions.ImportRejectedException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/** Writing and reading of the one-table spreadsheets that are exported and imported back. */
public final class Sheets {

    private static final String YES = "Sim";
    private static final String NO = "Não";

    /** A data line; {@code value} gives the text under a title, or empty. */
    public record Line(int number, Function<String, String> value) {
    }

    private Sheets() {
    }

    public static byte[] write(String name, List<String> headers, List<List<String>> rows) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(name);
            CellStyle bold = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            bold.setFont(font);
            line(sheet, 0, headers).forEach(cell -> cell.setCellStyle(bold));
            int number = 1;
            for (List<String> row : rows) {
                // Text cells are never read as formulas.
                line(sheet, number++, row);
            }
            for (int column = 0; column < headers.size(); column++) {
                sheet.setColumnWidth(column, (column < 3 ? 34 : 18) * 256);
            }
            sheet.createFreezePane(0, 1);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public static List<Line> read(byte[] file, List<String> headers, List<String> required) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(file))) {
            return lines(workbook.getSheetAt(0), headers, required);
        } catch (ImportRejectedException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            // Anything a damaged or hostile file can provoke inside the library.
            throw new ImportRejectedException(0, "UNREADABLE_FILE");
        }
    }

    /** Yes or no as people write it; {@code null} when it is neither. */
    public static Boolean flag(String text, boolean whenEmpty) {
        return switch (text.strip().toLowerCase(Locale.ROOT)) {
            case "" -> whenEmpty;
            case "sim", "s", "true", "1", "x" -> true;
            case "não", "nao", "n", "false", "0" -> false;
            default -> null;
        };
    }

    public static String answer(boolean value) {
        return value ? YES : NO;
    }

    private static List<Line> lines(Sheet sheet, List<String> headers, List<String> required) {
        DataFormatter format = new DataFormatter(Locale.ROOT);
        Map<String, Integer> columns = new HashMap<>();
        Row header = sheet.getRow(sheet.getFirstRowNum());
        if (header != null) {
            header.forEach(cell -> columns.put(key(format.formatCellValue(cell).strip()), cell.getColumnIndex()));
        }
        if (!required.stream().allMatch(title -> columns.containsKey(key(title)))) {
            throw new ImportRejectedException(0, "MISSING_COLUMNS");
        }
        List<Line> lines = new ArrayList<>();
        for (Row row : sheet) {
            if (row.getRowNum() == header.getRowNum()) {
                continue;
            }
            Map<String, String> values = new HashMap<>();
            headers.forEach(title -> {
                Integer column = columns.get(key(title));
                Cell cell = column == null ? null : row.getCell(column);
                values.put(title, cell == null ? "" : text(cell, format));
            });
            if (values.values().stream().anyMatch(value -> !value.isBlank())) {
                lines.add(new Line(row.getRowNum() + 1, values::get));
            }
        }
        return lines;
    }

    private static String text(Cell cell, DataFormatter format) {
        // A date cell is formatted by the file's own locale, so that day and month could be swapped.
        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getLocalDateTimeCellValue().toLocalDate().toString();
        }
        // A phone typed as a number must not come back in scientific notation.
        if (cell.getCellType() == CellType.NUMERIC && "General".equals(cell.getCellStyle().getDataFormatString())) {
            return BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
        }
        return format.formatCellValue(cell);
    }

    private static String key(String title) {
        return title.toLowerCase(Locale.ROOT);
    }

    private static List<Cell> line(Sheet sheet, int number, List<String> values) {
        Row row = sheet.createRow(number);
        List<Cell> cells = new ArrayList<>();
        for (String value : values) {
            Cell cell = row.createCell(cells.size());
            cell.setCellValue(value);
            cells.add(cell);
        }
        return cells;
    }
}
