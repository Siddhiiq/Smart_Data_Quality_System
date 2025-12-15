package com.smartdata.data_Quality.controller;

public class ValidationResult {

    private String fileId;
    private int rowsValidated;
    private String status;

    // Constructors
    public ValidationResult() {}
    
    // Getters & Setters
    public String getFileId() { return fileId; }
    public void setFileId(String fileId) { this.fileId = fileId; }
    public int getRowsValidated() { return rowsValidated; }
    public void setRowsValidated(int rowsValidated) { this.rowsValidated = rowsValidated; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
