package com.mca.video.repository;

import com.mca.video.model.ProcessingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * JPA Repository for performing database operations on {@link ProcessingLog} entities.
 */
@Repository
public interface ProcessingLogRepository extends JpaRepository<ProcessingLog, Integer> {
}
