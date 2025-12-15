package com.smartdata.data_Quality.repository;

import com.smartdata.data_Quality.model.DataFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DataFileRepository extends JpaRepository<DataFile, UUID> {}
