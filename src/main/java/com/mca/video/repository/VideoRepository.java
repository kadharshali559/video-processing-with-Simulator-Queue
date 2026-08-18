package com.mca.video.repository;

import com.mca.video.model.Video;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;

/**
 * JPA Repository for performing database operations on {@link Video} entities.
 * Includes custom queries to retrieve queue positions for users and admins.
 */
@Repository
public interface VideoRepository extends JpaRepository<Video, Integer> {
    
    @Query("SELECT v FROM Video v JOIN FETCH v.user LEFT JOIN Queue q ON q.video = v ORDER BY q.position ASC NULLS LAST, v.videoId DESC")
    List<Video> findAllVideosWithQueuePosition();

    @Query("SELECT v FROM Video v JOIN FETCH v.user LEFT JOIN Queue q ON q.video = v WHERE v.user.userId = :userId ORDER BY q.position ASC NULLS LAST, v.videoId DESC")
    List<Video> findVideosWithQueuePositionByUserId(@Param("userId") Integer userId);
    
    List<Video> findByUser_UserId(Integer userId);
    
    long countByUser_UserId(Integer userId);
    long countByStatus(String status);
    long countByUser_UserIdAndStatus(Integer userId, String status);
}
