package com.duc.crqa.testcase.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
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
 * <p>Every sheet named "Test Scenarios" followed by an optional number — "Test Scenarios 1", "Test Scenarios 2",
 * "Test Scenario 3" (case and spacing ignored) — is read, in workbook order; any other sheet (such as the testbook's
 * "Summary" results sheet, which also has a Summary column) is ignored. In each, the header row is the first row,
 * within the first 15, that has a "Summary" column; columns are matched by name (case, spacing and line breaks
 * ignored), so their order does not matter and unknown columns are ignored:
 * Summary, Description, Type, Test Steps, Expected Result, Conditions (or Precondition), Priority, Labels, Issue Type,
 * Story Link, Epic Link, Issue Link, Status Comments, Portal Status.
 *
 * <p>See {@code samples/testbook_template.xlsx} (downloadable next to the testbook upload) for the layout.
 */
public final class TestbookSheetReader {

    /** The sheets that hold scenarios: "Test Scenarios", "Test Scenarios 2", "test scenario 3" ... */
    public static final Pattern SCENARIO_SHEET = Pattern.compile("(?i)test\\s*scenarios?\\s*\\d*");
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

    /** One scenario row: its sheet, its 1-based row number in that sheet and its values by field. */
    public record ScenarioRow(String sheetName, int rowNumber, Map<String, String> values) {
        public String get(String field) {
            return values.get(field);
        }

        /** "Test Scenarios 2, row 5" — where to look in the testbook. */
        public String location() {
            return sheetName + ", row " + rowNumber;
        }
    }

    /** The scenarios of a testbook, and the sheets they were read from (in workbook order). */
    public record Scenarios(List<String> sheetNames, List<ScenarioRow> rows) {

        /** "Test Scenarios 1" or "Test Scenarios 1, Test Scenarios 2" — for messages. */
        public String sheetLabel() {
            return String.join(", ", sheetNames);
        }
    }

    private TestbookSheetReader() {
    }

    /**
     * Reads the scenario rows of every "Test Scenarios" sheet. Completely empty rows, and completely empty scenario
     * sheets, are skipped.
     *
     * @throws IllegalArgumentException when the file cannot be read, has no "Test Scenarios" sheet, or a scenario
     *                                  sheet with content has no Summary column
     */
    public static Scenarios read(byte[] workbookBytes) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(workbookBytes))) {
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();

            List<String> sheetNames = new ArrayList<>();
            List<ScenarioRow> rows = new ArrayList<>();
            boolean anyScenarioSheet = false;
            for (Sheet sheet : workbook) {
                if (!SCENARIO_SHEET.matcher(sheet.getSheetName().trim()).matches()) {
                    continue;   // e.g. the "Summary" results sheet
                }
                anyScenarioSheet = true;
                Map<Integer, String> fieldsByColumn = null;
                int headerRow = -1;
                for (int r = sheet.getFirstRowNum(); r <= Math.min(sheet.getLastRowNum(),
                        sheet.getFirstRowNum() + HEADER_SEARCH_ROWS); r++) {
                    Map<Integer, String> found = headerFields(sheet.getRow(r), formatter, evaluator);
                    if (found.containsValue("title")) {
                        fieldsByColumn = found;
                        headerRow = r;
                        break;
                    }
                }
                if (fieldsByColumn == null) {
                    if (hasContent(sheet, formatter, evaluator)) {
                        throw new IllegalArgumentException("The \"" + sheet.getSheetName()
                                + "\" sheet has no Summary column in its first " + HEADER_SEARCH_ROWS + " rows");
                    }
                    continue;   // an empty spare sheet
                }
                int before = rows.size();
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
                        rows.add(new ScenarioRow(sheet.getSheetName(), r + 1, values));
                    }
                }
                if (rows.size() > before) {
                    sheetNames.add(sheet.getSheetName());
                }
            }
            if (!anyScenarioSheet) {
                throw new IllegalArgumentException("The testbook has no \"Test Scenarios\" sheet (sheets named "
                        + "\"Test Scenarios 1\", \"Test Scenarios 2\" ... are read)");
            }
            return new Scenarios(sheetNames, rows);
        } catch (IOException | RuntimeException ex) {
            if (ex instanceof IllegalArgumentException iae && iae.getMessage() != null
                    && iae.getMessage().startsWith("The ")) {
                throw iae;
            }
            throw new IllegalArgumentException("The testbook could not be read as an Excel file: " + ex.getMessage(), ex);
        }
    }

    private static boolean hasContent(Sheet sheet, DataFormatter formatter, FormulaEvaluator evaluator) {
        for (Row row : sheet) {
            for (Cell cell : row) {
                if (text(cell, formatter, evaluator) != null) {
                    return true;
                }
            }
        }
        return false;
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
