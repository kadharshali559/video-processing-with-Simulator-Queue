package com.mca.video.repository;

import com.mca.video.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

/**
 * JPA Repository for performing database operations on {@link User} entities.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByUsername(String username);
    Optional<User> findByUsernameAndActive(String username, Boolean active);
    Optional<User> findByEmail(String email);
    List<User> findAllByOrderByUsernameAsc();
}
