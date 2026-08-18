package com.mca.video.repository;

import com.mca.video.model.Queue;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/**
 * JPA Repository for performing database operations on {@link Queue} entities.
 * Manages the ordered queue sequences and picks next waiting items.
 */
@Repository
public interface QueueRepository extends JpaRepository<Queue, Integer> {
    Optional<Queue> findByVideo_VideoId(Integer videoId);
    
    @Query("SELECT q FROM Queue q JOIN FETCH q.video v WHERE v.status = 'WAITING' ORDER BY q.position ASC")
    List<Queue> findNextWaitingVideo(Pageable pageable);

    @Query("SELECT COALESCE(MAX(q.position), 0) FROM Queue q")
    Integer findMaxPosition();
}
