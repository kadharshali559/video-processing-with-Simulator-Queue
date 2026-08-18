package com.mca.video.repository;

import com.mca.video.model.ProcessType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/**
 * JPA Repository for performing database operations on {@link ProcessType} entities.
 */
@Repository
public interface ProcessTypeRepository extends JpaRepository<ProcessType, Integer> {
    Optional<ProcessType> findByName(String name);
    List<ProcessType> findAllByOrderByNameAsc();
}
