package com.smartdata.data_Quality.service;

import com.smartdata.data_Quality.model.DataFile;
import com.smartdata.data_Quality.repository.DataFileRepository;
import com.smartdata.data_Quality.Util.CSVUtil;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.util.*;

@Service
public class DataFileService {

    private final DataFileRepository repository;
    private final CSVUtil csvUtil;
    private final String UPLOAD_FOLDER = "uploads";

    public DataFileService(DataFileRepository repository, CSVUtil csvUtil) {
        this.repository = repository;
        this.csvUtil = csvUtil;
    }

    // Upload File (unchanged behaviour)
    public DataFile uploadFile(MultipartFile file, String uploadedBy) throws Exception {
        csvUtil.ensureFolder(UPLOAD_FOLDER);

        UUID id = UUID.randomUUID();
        String storedFileName = id + "_" + file.getOriginalFilename();
        String storedPath = UPLOAD_FOLDER + "/" + storedFileName;

        Files.copy(file.getInputStream(), Paths.get(storedPath));

        List<Map<String,String>> rows = csvUtil.parseCSV(storedPath);

        DataFile data = new DataFile();
        data.setId(id);
        data.setFilename(storedFileName);
        data.setOriginalName(file.getOriginalFilename());
        data.setSizeBytes(file.getSize());
        data.setUploadedBy(uploadedBy);
        data.setUploadedAt(OffsetDateTime.now());
        data.setTotalRows(rows.size());
        data.setStatus("UPLOADED");

        return repository.save(data);
    }

    // Validate duplicates + missing fields — returns map ready for controller
    public Map<String,Object> validate(UUID id) throws Exception {
        DataFile file = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found"));

        String path = UPLOAD_FOLDER + "/" + file.getFilename();
        List<Map<String,String>> rows = csvUtil.parseCSV(path);

        Map<String,Object> validation = csvUtil.validateCSV(rows);

        // update DB metadata
        Object dupCountObj = validation.get("duplicateCount");
        int dupCount = dupCountObj instanceof Integer ? (Integer) dupCountObj : ((Number)dupCountObj).intValue();
        file.setDuplicateCount(dupCount);
        file.setStatus("VALIDATED");
        repository.save(file);

        // wrap in required response structure
        Map<String,Object> response = new HashMap<>();
        response.put("totalRows", validation.get("totalRows"));
        response.put("duplicateCount", validation.get("duplicateCount"));
        response.put("duplicates", validation.get("duplicates"));
        response.put("missingFieldsCount", validation.get("missingFieldsCount"));
        response.put("missingFieldsRows", validation.get("missingFieldsRows"));
        return response;
    }

    // Fetch rows: return correct rows first then duplicates
    public Map<String, List<Map<String,String>>> fetchRows(UUID id) throws Exception {
        DataFile file = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found"));

        String path = UPLOAD_FOLDER + "/" + file.getFilename();
        List<Map<String,String>> rows = csvUtil.parseCSV(path);

        Map<String,Object> validation = csvUtil.validateCSV(rows);

        // duplicates list gives rowNumber and duplicateOfRow
        List<Map<String,Object>> duplicates = (List<Map<String,Object>>) validation.get("duplicates");

        // mark duplicates in a boolean array
        boolean[] isDup = new boolean[rows.size()];
        for (Map<String,Object> d : duplicates) {
            int rowNum = ((Number)d.get("rowNumber")).intValue();
            int idx = rowNum - 2; // convert CSV rowNumber to index in rows array
            if (idx >= 0 && idx < rows.size()) isDup[idx] = true;
        }

        List<Map<String,String>> correctRows = new ArrayList<>();
        List<Map<String,String>> duplicateRows = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            if (!isDup[i]) correctRows.add(rows.get(i));
        }
        for (int i = 0; i < rows.size(); i++) {
            if (isDup[i]) duplicateRows.add(rows.get(i));
        }

        Map<String, List<Map<String,String>>> out = new HashMap<>();
        out.put("correctRows", correctRows);
        out.put("duplicateRows", duplicateRows);
        return out;
    }

    // Export CSV (unchanged)
    public String exportCsv(UUID id) throws Exception {
        Map<String, List<Map<String,String>>> rowsMap = fetchRows(id);
        List<Map<String,String>> allRows = new ArrayList<>();
        allRows.addAll(rowsMap.get("correctRows"));
        allRows.addAll(rowsMap.get("duplicateRows"));
        return csvUtil.generateCSV(allRows);
    }

    // Delete File (unchanged)
    public void delete(UUID id) throws Exception {
        DataFile file = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("File not found"));

        Files.deleteIfExists(Paths.get(UPLOAD_FOLDER + "/" + file.getFilename()));
        repository.delete(file);
    }
}
