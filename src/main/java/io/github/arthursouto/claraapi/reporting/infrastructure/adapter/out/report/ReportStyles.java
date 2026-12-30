package io.github.arthursouto.claraapi.reporting.infrastructure.adapter.out.report;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.util.HexFormat;

/** A neutral look: black on white, grey rules, and colour only where something is urgent. */
final class ReportStyles {

    private static final String INK = "1A1A1A";
    private static final String MUTED = "6B6B6B";
    private static final String RULE = "D9D9D9";
    private static final String SHADE = "F2F2F2";
    private static final String URGENT = "9B1C1C";

    final XSSFCellStyle title;
    final XSSFCellStyle subtitle;
    final XSSFCellStyle section;
    final XSSFCellStyle header;
    final XSSFCellStyle headerLeft;
    final XSSFCellStyle number;
    final XSSFCellStyle text;
    final XSSFCellStyle longText;
    final XSSFCellStyle centered;
    final XSSFCellStyle urgent;
    final XSSFCellStyle date;
    final XSSFCellStyle dateTime;
    final XSSFCellStyle percent;
    final XSSFCellStyle total;
    final XSSFCellStyle totalText;
    final XSSFCellStyle totalPercent;
    final XSSFCellStyle indicatorLabel;
    final XSSFCellStyle indicator;
    final XSSFCellStyle indicatorPercent;
    final XSSFCellStyle filterLabel;
    final XSSFCellStyle filterList;
    final XSSFCellStyle filterDate;
    final XSSFCellStyle note;

    private final XSSFWorkbook workbook;

    ReportStyles(XSSFWorkbook workbook) {
        this.workbook = workbook;
        title = style(font(16, true, INK), HorizontalAlignment.LEFT);
        subtitle = style(font(9, false, MUTED), HorizontalAlignment.LEFT);
        rule(subtitle, INK, BorderStyle.MEDIUM);
        section = style(font(11, true, INK), HorizontalAlignment.LEFT);
        rule(section, INK, BorderStyle.THIN);
        header = header(HorizontalAlignment.CENTER);
        headerLeft = header(HorizontalAlignment.LEFT);

        number = cell(HorizontalAlignment.CENTER, null);
        text = cell(HorizontalAlignment.LEFT, null);
        longText = cell(HorizontalAlignment.LEFT, null);
        longText.setWrapText(true);
        centered = cell(HorizontalAlignment.CENTER, null);
        urgent = cell(HorizontalAlignment.CENTER, null);
        urgent.setFont(font(10, true, URGENT));
        date = cell(HorizontalAlignment.CENTER, "dd/mm/yyyy");
        dateTime = cell(HorizontalAlignment.CENTER, "dd/mm/yyyy hh:mm");
        percent = cell(HorizontalAlignment.CENTER, "0%");

        total = total(HorizontalAlignment.CENTER, null);
        totalText = total(HorizontalAlignment.LEFT, null);
        totalPercent = total(HorizontalAlignment.CENTER, "0%");

        indicatorLabel = style(font(9, false, MUTED), HorizontalAlignment.LEFT);
        indicator = style(font(22, false, INK), HorizontalAlignment.LEFT);
        rule(indicator, RULE, BorderStyle.THIN);
        indicatorPercent = style(font(22, false, INK), HorizontalAlignment.LEFT);
        indicatorPercent.setDataFormat(workbook.createDataFormat().getFormat("0%"));
        rule(indicatorPercent, RULE, BorderStyle.THIN);

        filterLabel = style(font(9, false, MUTED), HorizontalAlignment.RIGHT);
        filterList = input(null);
        filterDate = input("dd/mm/yyyy");
        note = style(font(9, false, MUTED), HorizontalAlignment.LEFT);
    }

    private XSSFCellStyle header(HorizontalAlignment alignment) {
        XSSFCellStyle style = style(font(10, true, INK), alignment);
        fill(style, SHADE);
        style.setWrapText(true);
        rule(style, INK, BorderStyle.THIN);
        return style;
    }

    private XSSFCellStyle cell(HorizontalAlignment alignment, String format) {
        XSSFCellStyle style = style(font(10, false, INK), alignment);
        rule(style, RULE, BorderStyle.THIN);
        if (format != null) {
            style.setDataFormat(workbook.createDataFormat().getFormat(format));
        }
        return style;
    }

    private XSSFCellStyle total(HorizontalAlignment alignment, String format) {
        XSSFCellStyle style = cell(alignment, format);
        style.setFont(font(10, true, INK));
        style.setBorderTop(BorderStyle.THIN);
        style.setTopBorderColor(color(INK));
        return style;
    }

    private XSSFCellStyle input(String format) {
        XSSFCellStyle style = cell(HorizontalAlignment.CENTER, format);
        fill(style, SHADE);
        rule(style, INK, BorderStyle.THIN);
        return style;
    }

    private XSSFFont font(int size, boolean bold, String hex) {
        XSSFFont font = workbook.createFont();
        font.setFontName("Arial");
        font.setFontHeightInPoints((short) size);
        font.setBold(bold);
        font.setColor(color(hex));
        return font;
    }

    private XSSFCellStyle style(XSSFFont font, HorizontalAlignment alignment) {
        XSSFCellStyle style = workbook.createCellStyle();
        style.setFont(font);
        style.setAlignment(alignment);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private static void fill(XSSFCellStyle style, String hex) {
        style.setFillForegroundColor(color(hex));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
    }

    private static void rule(XSSFCellStyle style, String hex, BorderStyle border) {
        style.setBorderBottom(border);
        style.setBottomBorderColor(color(hex));
    }

    private static XSSFColor color(String hex) {
        return new XSSFColor(HexFormat.of().parseHex(hex), null);
    }
}
