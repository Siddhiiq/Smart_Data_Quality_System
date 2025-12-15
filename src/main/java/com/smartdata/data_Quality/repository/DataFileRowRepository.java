package com.smartdata.data_Quality.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.smartdata.data_Quality.model.DataFileRow;

public interface DataFileRowRepository extends JpaRepository<DataFileRow, Long> {
    List<DataFileRow> findByFileIdOrderByRowIndexAsc(UUID fileId);
    long countByFileId(UUID fileId);
}
