package com.ellectronic.voting.reporting.export;

import java.util.List;

public record ReportTable(
  String sheetName,
  List<String> headers,
  List<List<String>> rows
) {

  public static String sanitizeFormulaCell(String value) {
    if (value == null || value.isEmpty()) {
      return "";
    }
    char first = value.charAt(0);
    if (isFormulaTrigger(first) || first == '\t' || first == '\r') {
      return "'" + value;
    }
    String trimmedLeading = value.stripLeading();
    if (!trimmedLeading.isEmpty() && isFormulaTrigger(trimmedLeading.charAt(0))) {
      return "'" + value;
    }
    return value;
  }

  private static boolean isFormulaTrigger(char c) {
    return c == '=' || c == '+' || c == '-' || c == '@';
  }
}
