package com.smartdata.data_Quality.controller;

import com.smartdata.data_Quality.model.DataFile;
import com.smartdata.data_Quality.service.DataFileService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequestMapping("/api/files")
public class DataFileController {

    private final DataFileService service;

    public DataFileController(DataFileService service) {
        this.service = service;
    }

    // Upload: POST /api/files/upload (unchanged)
    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam(value = "uploadedBy", required = false, defaultValue = "web-user") String uploadedBy) {
        try {
            DataFile saved = service.uploadFile(file, uploadedBy);
            return ResponseEntity.ok(saved);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String,Object> err = new HashMap<>();
            err.put("status","error");
            err.put("message", e.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }

    // Validate: POST /api/files/{id}/validate
    @PostMapping("/{id}/validate")
    public ResponseEntity<?> validate(@PathVariable UUID id) {
        try {
            Map<String,Object> res = service.validate(id);
            Map<String,Object> wrapper = new HashMap<>();
            wrapper.put("status", "success");
            wrapper.put("data", res);
            return ResponseEntity.ok(wrapper);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String,Object> err = new HashMap<>();
            err.put("status","error");
            err.put("message", e.getMessage());
            return ResponseEntity.status(404).body(err);
        }
    }

    // Fetch rows: GET /api/files/{id}/rows
    @GetMapping("/{id}/rows")
    public ResponseEntity<?> rows(@PathVariable UUID id) {
        try {
            Map<String, List<Map<String,String>>> rows = service.fetchRows(id);
            Map<String,Object> wrapper = new HashMap<>();
            wrapper.put("status","success");
            wrapper.put("data", rows);
            return ResponseEntity.ok(wrapper);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String,Object> err = new HashMap<>();
            err.put("status","error");
            err.put("message", e.getMessage());
            return ResponseEntity.status(404).body(err);
        }
    }

    // Export CSV: GET /api/files/export/{id}
    @GetMapping("/export/{id}")
    public ResponseEntity<?> export(@PathVariable UUID id) {
        try {
            String csv = service.exportCsv(id);
            byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"export.csv\"")
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(bytes);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String,Object> err = new HashMap<>();
            err.put("status","error");
            err.put("message", e.getMessage());
            return ResponseEntity.status(404).body(err);
        }
    }

    // Delete file: DELETE /api/files/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable UUID id) {
        try {
            service.delete(id);
            Map<String,Object> ok = new HashMap<>();
            ok.put("status","success");
            ok.put("message","File deleted");
            return ResponseEntity.ok(ok);
        } catch (Exception e) {
            e.printStackTrace();
            Map<String,Object> err = new HashMap<>();
            err.put("status","error");
            err.put("message", e.getMessage());
            return ResponseEntity.status(404).body(err);
        }
    }
}
