package com.ellectronic.voting.reporting.export;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Component
public class CsvReportFormatter {

  public byte[] format(ReportTable table) {
    StringBuilder builder = new StringBuilder();
    appendRow(builder, table.headers());
    for (List<String> row : table.rows()) {
      appendRow(builder, row);
    }
    return builder.toString().getBytes(StandardCharsets.UTF_8);
  }

  private void appendRow(StringBuilder builder, List<String> cells) {
    for (int i = 0; i < cells.size(); i++) {
      if (i > 0) {
        builder.append(',');
      }
      builder.append(escapeCell(cells.get(i)));
    }
    builder.append("\r\n");
  }

  private String escapeCell(String rawValue) {
    String sanitized = ReportTable.sanitizeFormulaCell(rawValue);
    boolean needsQuoting = sanitized.indexOf(',') >= 0
      || sanitized.indexOf('"') >= 0
      || sanitized.indexOf('\n') >= 0
      || sanitized.indexOf('\r') >= 0;

    if (!needsQuoting) {
      return sanitized;
    }
    return "\"" + sanitized.replace("\"", "\"\"") + "\"";
  }
}
