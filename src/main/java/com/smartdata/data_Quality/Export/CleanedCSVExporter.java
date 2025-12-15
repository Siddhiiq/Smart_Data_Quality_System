package com.smartdata.data_Quality.Export;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;

import javax.servlet.http.HttpServletResponse;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.List;
import java.util.Map;

public class CleanedCSVExporter {
    public static void streamToResponse(jakarta.servlet.http.HttpServletResponse response,
                                        List<String> headers,
                                        List<Map<String,Object>> rows) throws Exception {
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"export.csv\"");
        try (Writer writer = new OutputStreamWriter(response.getOutputStream());
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT.withHeader(headers.toArray(new String[0])))) {
            for (Map<String,Object> row : rows) {
                Object[] vals = new Object[headers.size()];
                for (int i = 0; i < headers.size(); i++) {
                    Object v = row.get(headers.get(i));
                    vals[i] = v == null ? "" : v;
                }
                printer.printRecord(vals);
            }
            printer.flush();
        }
    }
}
