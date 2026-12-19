package com.ellectronic.voting.reporting.export;

import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

@Component
public class XlsxReportFormatter {

  public byte[] format(ReportTable table) {
    try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      try (Workbook workbook = new Workbook(out, "Student Vote", "1.0")) {
        Worksheet sheet = workbook.newWorksheet(sanitizeSheetName(table.sheetName()));

        List<String> headers = table.headers();
        for (int col = 0; col < headers.size(); col++) {
          sheet.value(0, col, ReportTable.sanitizeFormulaCell(headers.get(col)));
          sheet.style(0, col).bold().set();
        }

        List<List<String>> rows = table.rows();
        for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
          List<String> row = rows.get(rowIndex);
          for (int col = 0; col < row.size(); col++) {
            sheet.value(rowIndex + 1, col, ReportTable.sanitizeFormulaCell(row.get(col)));
          }
        }

        workbook.finish();
      }
      return out.toByteArray();
    } catch (IOException exception) {
      throw new UncheckedIOException("Failed to generate XLSX report.", exception);
    }
  }

  private String sanitizeSheetName(String name) {
    String cleaned = (name == null || name.isBlank()) ? "Report" : name.replaceAll("[\\\\/?*\\[\\]:]", " ").trim();
    if (cleaned.isEmpty()) {
      return "Report";
    }
    return cleaned.length() > 31 ? cleaned.substring(0, 31) : cleaned;
  }
}
