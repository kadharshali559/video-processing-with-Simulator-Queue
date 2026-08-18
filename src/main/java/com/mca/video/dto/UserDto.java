package com.mca.video.dto;

import java.sql.Timestamp;

/**
 * Data Transfer Object representing user account information, including video uploads count.
 */
public class UserDto {
    public int userId;
    public String username;
    public String email;
    public String role;
    public boolean active;
    public Timestamp createdAt;
    public int videoCount;

    public UserDto() {
    }

    public UserDto(int userId, String username, String email, String role, boolean active, Timestamp createdAt, int videoCount) {
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.role = role;
        this.active = active;
        this.createdAt = createdAt;
        this.videoCount = videoCount;
    }
}
