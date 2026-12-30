package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;

final class Cells {

    private Cells() {
    }

    static XSSFCell at(XSSFSheet sheet, int row, int column, XSSFCellStyle style) {
        XSSFRow line = sheet.getRow(row) == null ? sheet.createRow(row) : sheet.getRow(row);
        XSSFCell cell = line.getCell(column) == null ? line.createCell(column) : line.getCell(column);
        cell.setCellStyle(style);
        return cell;
    }

    /** Fills every cell of the range with the style, so the merged area is painted as a whole. */
    static XSSFCell merged(XSSFSheet sheet, int row, int first, int last, XSSFCellStyle style) {
        for (int column = first; column <= last; column++) {
            at(sheet, row, column, style);
        }
        if (last > first) {
            sheet.addMergedRegion(new CellRangeAddress(row, row, first, last));
        }
        return at(sheet, row, first, style);
    }

    /** The heading shared by every sheet, and a page that prints one sheet wide. */
    static void heading(XSSFSheet sheet, ReportStyles styles, int lastColumn, String title, String subtitle) {
        sheet.setDisplayGridlines(false);
        merged(sheet, 0, 0, lastColumn, styles.title).setCellValue(title);
        sheet.getRow(0).setHeightInPoints(28);
        merged(sheet, 1, 0, lastColumn, styles.subtitle).setCellValue(subtitle);
        sheet.getRow(1).setHeightInPoints(18);
        sheet.getPrintSetup().setLandscape(true);
        sheet.setFitToPage(true);
        sheet.getPrintSetup().setFitWidth((short) 1);
        sheet.getPrintSetup().setFitHeight((short) 0);
        sheet.getFooter().setRight("Página &P de &N");
        sheet.getFooter().setLeft("Uso interno. Contém dados pessoais.");
    }
}
