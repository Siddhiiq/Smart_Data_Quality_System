package com.smartdata.data_Quality.Util;

import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class CSVUtil {

    // If you want to change the required headers, update this list.
    // But code will also work with any header set (missing fields reported by header names found in file).
    private static final List<String> DEFAULT_REQUIRED_HEADERS = Arrays.asList(
            "id", "firstName", "lastName", "email", "department", "salary"
    );

    public void ensureFolder(String folder) throws Exception {
        Path path = Path.of(folder);
        if (!Files.exists(path)) {
            Files.createDirectories(path);
        }
    }

    // Parse CSV into list of maps. Uses simple comma-split; preserves header names exactly.
    public List<Map<String, String>> parseCSV(String path) throws Exception {
        List<Map<String, String>> rows = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line;
            String[] headers = null;
            int lineNum = 0;
            while ((line = br.readLine()) != null) {
                // NOTE: This split is simple — it assumes no embedded commas inside quoted values.
                // If your CSV contains quoted commas, replace with a proper CSV parser.
                String[] values = line.split(",", -1);
                if (lineNum == 0) {
                    headers = Arrays.stream(values).map(String::trim).toArray(String[]::new);
                } else {
                    Map<String, String> row = new LinkedHashMap<>();
                    for (int i = 0; i < headers.length; i++) {
                        String key = headers[i];
                        String val = i < values.length ? values[i].trim() : "";
                        row.put(key, val);
                    }
                    rows.add(row);
                }
                lineNum++;
            }
        }
        return rows;
    }

    /**
     * Validate rows:
     * - missing fields per row (will check headers found in file; if default required exists, check them too)
     * - duplicate detection using Option A:
     *     - if columnCount <= 6 -> require >=3 matching columns to mark duplicate
     *     - if columnCount > 6 -> require >=4 matching columns to mark duplicate
     *
     * Returns a map shaped for the controller to return exactly:
     * {
     *   totalRows, duplicateCount, duplicates: [{rowNumber, duplicateOfRow}, ...],
     *   missingFieldsCount, missingFieldsRows: [{rowNumber, fields:[...]}]
     * }
     */
    public Map<String, Object> validateCSV(List<Map<String, String>> rows) {
        Map<String, Object> out = new HashMap<>();

        if (rows == null || rows.isEmpty()) {
            out.put("totalRows", 0);
            out.put("duplicateCount", 0);
            out.put("duplicates", Collections.emptyList());
            out.put("missingFieldsCount", 0);
            out.put("missingFieldsRows", Collections.emptyList());
            return out;
        }

        // headers found from the first row (LinkedHashMap preserves order)
        List<String> headers = new ArrayList<>(rows.get(0).keySet());
        int columnCount = headers.size();

        // Determine threshold based on Option A
        int threshold = columnCount <= 6 ? 3 : 4;

        // Missing fields: check each row for blank/empty values for headers that exist in file.
        List<Map<String, Object>> missingFieldsRows = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Map<String, String> row = rows.get(i);
            List<String> missingCols = new ArrayList<>();
            // Check default required headers too if present in file; otherwise check all headers for blank values
            for (String h : headers) {
                String v = row.get(h);
                if (v == null || v.trim().isEmpty()) {
                    missingCols.add(h);
                }
            }
            if (!missingCols.isEmpty()) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("rowNumber", i + 2); // +2 because upload parsing excludes header line; make row numbers match CSV (header=1)
                entry.put("fields", missingCols);
                missingFieldsRows.add(entry);
            }
        }

        // Duplicate detection using combinations of fields of size = threshold
        // Build combinations of header indices
        List<int[]> combinations = generateCombinations(columnCount, threshold);

        // We'll collect duplicates in a set to avoid duplicates of duplicates
        boolean[] isDuplicate = new boolean[rows.size()];
        int[] duplicateOf = new int[rows.size()]; // store first row index that it duplicates (1-based CSV rowNumber)

        // For each combination, map tuple -> first occurrence row index
        for (int[] combo : combinations) {
            Map<String, Integer> map = new HashMap<>(rows.size() * 2);
            for (int i = 0; i < rows.size(); i++) {
                if (isDuplicate[i]) continue; // already flagged by previous combo

                Map<String, String> row = rows.get(i);
                String key = buildKeyForCombo(row, headers, combo);

                if (map.containsKey(key)) {
                    int firstIndex = map.get(key);
                    isDuplicate[i] = true;
                    duplicateOf[i] = firstIndex; // firstIndex is 1-based as stored below
                } else {
                    map.put(key, i + 2); // store CSV rowNumber (header = 1), so first data row = 2
                }
            }
        }

        // Gather duplicates list
        List<Map<String, Object>> duplicates = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            if (isDuplicate[i]) {
                Map<String, Object> d = new HashMap<>();
                d.put("rowNumber", i + 2);
                d.put("duplicateOfRow", duplicateOf[i]); // duplicateOf stored as CSV rowNumber
                duplicates.add(d);
            }
        }

        out.put("totalRows", rows.size());
        out.put("duplicateCount", duplicates.size());
        out.put("duplicates", duplicates);
        out.put("missingFieldsCount", missingFieldsRows.size());
        out.put("missingFieldsRows", missingFieldsRows);

        return out;
    }

    // helper: build key string for selected combo of headers (combo contains indices)
    private String buildKeyForCombo(Map<String, String> row, List<String> headers, int[] combo) {
        StringBuilder sb = new StringBuilder();
        for (int idx : combo) {
            String key = headers.get(idx);
            String val = row.getOrDefault(key, "");
            sb.append(val == null ? "" : val.trim()).append("||");
        }
        return sb.toString();
    }

    // generate combinations of indices [0..n-1] choose k
    private List<int[]> generateCombinations(int n, int k) {
        List<int[]> result = new ArrayList<>();
        combineHelper(0, n, k, new ArrayList<>(), result);
        return result;
    }

    private void combineHelper(int start, int n, int k, List<Integer> current, List<int[]> result) {
        if (current.size() == k) {
            int[] arr = current.stream().mapToInt(Integer::intValue).toArray();
            result.add(arr);
            return;
        }
        if (start >= n) return;
        for (int i = start; i < n; i++) {
            current.add(i);
            combineHelper(i + 1, n, k, current, result);
            current.remove(current.size() - 1);
        }
    }

    // helper: generate CSV string from list-of-maps (keeps header order)
    public String generateCSV(List<Map<String, String>> rows) throws Exception {
        if (rows == null || rows.isEmpty()) return "";

        List<String> headers = new ArrayList<>(rows.get(0).keySet());
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", headers)).append("\n");
        for (Map<String, String> r : rows) {
            List<String> vals = new ArrayList<>();
            for (String h : headers) {
                String v = r.getOrDefault(h, "");
                // escape commas by quoting if needed (simple)
                if (v.contains(",")) {
                    v = "\"" + v.replace("\"", "\"\"") + "\"";
                }
                vals.add(v);
            }
            sb.append(String.join(",", vals)).append("\n");
        }
        return sb.toString();
    }
}
