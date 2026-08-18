package com.mca.video;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the StreamFlow Video Processing Queue Web Application.
 * Configures Spring Boot and enables background task scheduling for the queue processor.
 */
@SpringBootApplication
@EnableScheduling
public class VideoQueueApplication {
    public static void main(String[] args) {
        SpringApplication.run(VideoQueueApplication.class, args);
    }
}
