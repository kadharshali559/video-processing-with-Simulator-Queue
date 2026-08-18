package com.mca.video.dto;

/**
 * Data Transfer Object containing video status, statistics and owner info.
 */
public class VideoDto {
    public int id;
    public String videoName;
    public String storedName;
    public String category;
    public String status;
    public int progress;
    public String ownerName;
    public String position;

    public VideoDto() {
    }

    public VideoDto(int id, String videoName, String storedName, String category, String status, int progress, String ownerName, String position) {
        this.id = id;
        this.videoName = videoName;
        this.storedName = storedName;
        this.category = category;
        this.status = status;
        this.progress = progress;
        this.ownerName = ownerName;
        this.position = position;
    }
}
