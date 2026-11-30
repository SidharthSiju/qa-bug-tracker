package com.duc.crqa.testcase.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

/**
 * Reads the test scenarios of a testbook (Excel) into rows of field values, keyed by test case field.
 *
 * <p>The sheet is "Test Scenarios 1" (or, failing that, the first sheet with a "Summary" header). The header row is
 * the first row, within the first 15, that has a "Summary" column; columns are matched by name (case, spacing and line
 * breaks ignored), so their order does not matter and unknown columns are ignored:
 * Summary, Description, Type, Test Steps, Expected Result, Conditions (or Precondition), Priority, Labels, Issue Type,
 * Story Link, Epic Link, Issue Link, Status Comments, Portal Status.
 */
public final class TestbookSheetReader {

    public static final String SHEET_NAME = "Test Scenarios 1";
    private static final int HEADER_SEARCH_ROWS = 15;

    /** Header name (normalised) -> test case field. */
    private static final Map<String, String> COLUMNS = new LinkedHashMap<>();

    static {
        COLUMNS.put("summary", "title");
        COLUMNS.put("description", "description");
        COLUMNS.put("type", "testType");
        COLUMNS.put("test steps", "testSteps");
        COLUMNS.put("expected result", "expectedResult");
        COLUMNS.put("expected results", "expectedResult");
        COLUMNS.put("conditions", "precondition");
        COLUMNS.put("condition", "precondition");
        COLUMNS.put("precondition", "precondition");
        COLUMNS.put("preconditions", "precondition");
        COLUMNS.put("priority", "priority");
        COLUMNS.put("labels", "labels");
        COLUMNS.put("issue type", "issueType");
        COLUMNS.put("story link", "storyLink");
        COLUMNS.put("epic link", "epicLink");
        COLUMNS.put("issue link", "issueLink");
        COLUMNS.put("status comments", "statusComments");
        COLUMNS.put("portal status", "portalStatus");
    }

    /** One scenario row: its 1-based row number in the sheet and its values by field. */
    public record ScenarioRow(int rowNumber, Map<String, String> values) {
        public String get(String field) {
            return values.get(field);
        }
    }

    /** The scenarios of a testbook, and the sheet they were read from. */
    public record Scenarios(String sheetName, List<ScenarioRow> rows) {
    }

    private TestbookSheetReader() {
    }

    /**
     * Reads the scenario rows of a testbook. Completely empty rows are skipped.
     *
     * @throws IllegalArgumentException when the file cannot be read or has no scenario sheet / Summary column
     */
    public static Scenarios read(byte[] workbookBytes) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(workbookBytes))) {
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();

            Sheet sheet = null;
            Map<Integer, String> fieldsByColumn = null;
            int headerRow = -1;
            List<Sheet> candidates = new ArrayList<>();
            for (Sheet s : workbook) {
                if (s.getSheetName().trim().equalsIgnoreCase(SHEET_NAME)) {
                    candidates.add(0, s);   // the named sheet first
                } else {
                    candidates.add(s);
                }
            }
            for (Sheet candidate : candidates) {
                for (int r = candidate.getFirstRowNum(); r <= Math.min(candidate.getLastRowNum(),
                        candidate.getFirstRowNum() + HEADER_SEARCH_ROWS); r++) {
                    Map<Integer, String> found = headerFields(candidate.getRow(r), formatter, evaluator);
                    if (found.containsValue("title")) {
                        sheet = candidate;
                        fieldsByColumn = found;
                        headerRow = r;
                        break;
                    }
                }
                if (sheet != null) {
                    break;
                }
            }
            if (sheet == null) {
                throw new IllegalArgumentException("The testbook has no \"" + SHEET_NAME
                        + "\" sheet with a Summary column");
            }

            List<ScenarioRow> rows = new ArrayList<>();
            for (int r = headerRow + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }
                Map<String, String> values = new LinkedHashMap<>();
                for (Map.Entry<Integer, String> column : fieldsByColumn.entrySet()) {
                    String value = text(row.getCell(column.getKey()), formatter, evaluator);
                    if (value != null) {
                        values.putIfAbsent(column.getValue(), value);
                    }
                }
                if (!values.isEmpty()) {
                    rows.add(new ScenarioRow(r + 1, values));
                }
            }
            return new Scenarios(sheet.getSheetName(), rows);
        } catch (IOException | RuntimeException ex) {
            if (ex instanceof IllegalArgumentException iae && iae.getMessage() != null
                    && iae.getMessage().startsWith("The testbook")) {
                throw iae;
            }
            throw new IllegalArgumentException("The testbook could not be read as an Excel file: " + ex.getMessage(), ex);
        }
    }

    private static Map<Integer, String> headerFields(Row row, DataFormatter formatter, FormulaEvaluator evaluator) {
        Map<Integer, String> fields = new LinkedHashMap<>();
        if (row == null) {
            return fields;
        }
        for (Cell cell : row) {
            String header = text(cell, formatter, evaluator);
            if (header == null) {
                continue;
            }
            String field = COLUMNS.get(header.replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT));
            if (field != null && !fields.containsValue(field)) {
                fields.put(cell.getColumnIndex(), field);
            }
        }
        return fields;
    }

    /** The cell as the user sees it in Excel (formulas evaluated), trimmed; {@code null} when blank. */
    private static String text(Cell cell, DataFormatter formatter, FormulaEvaluator evaluator) {
        if (cell == null) {
            return null;
        }
        String value = formatter.formatCellValue(cell, evaluator);
        if (value == null) {
            return null;
        }
        value = value.replace("\r\n", "\n").trim();
        return value.isEmpty() ? null : value;
    }
}
