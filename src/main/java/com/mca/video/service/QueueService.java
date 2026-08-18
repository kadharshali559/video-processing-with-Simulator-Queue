package com.mca.video.service;

import com.mca.video.model.ProcessingLog;
import com.mca.video.model.Queue;
import com.mca.video.model.Video;
import com.mca.video.repository.ProcessingLogRepository;
import com.mca.video.repository.QueueRepository;
import com.mca.video.repository.VideoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Service handling background queue processing for uploaded videos.
 * Manages invocation of external FFmpeg processes for scaling, watermarking,
 * adjusting playback speed, and frame rates.
 */
@Service
public class QueueService {

    private static final Logger logger = LoggerFactory.getLogger(QueueService.class);

    private volatile boolean active = false;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private QueueRepository queueRepository;

    @Autowired
    private ProcessingLogRepository processingLogRepository;

    @Value("${streamflow.upload-dir}")
    private String uploadDir;

    @Value("${streamflow.ffmpeg-path}")
    private String ffmpegPath;

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Starts or resumes the processing queue and transitions any paused videos back to processing.
     */
    @Transactional
    public void startQueue() {
        this.active = true;
        logger.info("Video queue processing has been started/resumed.");
        
        List<Video> pausedVideos = videoRepository.findAll().stream()
                .filter(video -> "PAUSED".equals(video.getStatus()))
                .toList();
        
        for (Video video : pausedVideos) {
            video.setStatus("PROCESSING");
            videoRepository.save(video);
            logger.info("Transitioned video (ID: {}) from PAUSED back to PROCESSING.", video.getVideoId());
        }
    }

    /**
     * Pauses the queue and sets currently processing videos to PAUSED.
     */
    @Transactional
    public void pauseQueue() {
        this.active = false;
        logger.info("Video queue processing has been paused.");
        
        List<Video> processingVideos = videoRepository.findAll().stream()
                .filter(video -> "PROCESSING".equals(video.getStatus()))
                .toList();
        
        for (Video video : processingVideos) {
            video.setStatus("PAUSED");
            videoRepository.save(video);
            logger.info("Transitioned video (ID: {}) to PAUSED.", video.getVideoId());
        }
    }

    /**
     * Stops the queue and resets all active/paused videos back to WAITING status.
     */
    @Transactional
    public void stopQueue() {
        this.active = false;
        logger.info("Video queue processing has been stopped and reset.");
        
        List<Video> activeOrPausedVideos = videoRepository.findAll().stream()
                .filter(video -> "PROCESSING".equals(video.getStatus()) || "PAUSED".equals(video.getStatus()))
                .toList();
        
        for (Video video : activeOrPausedVideos) {
            video.setStatus("WAITING");
            video.setProgress(0);
            videoRepository.save(video);
            logger.info("Reset video (ID: {}) back to WAITING status and progress to 0%.", video.getVideoId());
        }
    }

    /**
     * Skips currently processing videos, marking them as SKIPPED.
     */
    @Transactional
    public void skipCurrentVideo() {
        logger.info("Skipping the currently active video in the queue.");
        
        List<Video> processingVideos = videoRepository.findAll().stream()
                .filter(video -> "PROCESSING".equals(video.getStatus()))
                .toList();
        
        for (Video video : processingVideos) {
            video.setStatus("SKIPPED");
            videoRepository.save(video);
            logger.info("Skipped video (ID: {}). Status set to SKIPPED.", video.getVideoId());
        }
    }

    /**
     * Scheduled task checking the queue every 5 seconds for waiting items
     * and processing them sequentially using FFmpeg.
     */
    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void processQueue() {
        if (!active) {
            return;
        }

        // Pull the next WAITING video from the queue table (ordered by position)
        List<Queue> queueList = queueRepository.findNextWaitingVideo(org.springframework.data.domain.PageRequest.of(0, 1));
        if (queueList.isEmpty()) {
            return;
        }

        Queue queueItem = queueList.get(0);
        Video video = queueItem.getVideo();
        int videoId = video.getVideoId();
        String storedName = video.getStoredName();
        String category = video.getCategory();
        String resolution = video.getResolution();
        Integer fps = video.getFps();

        try {
            logger.info("Starting background processing for video ID: {}, category: {}", videoId, category);
            
            // Mark state as processing and log the start event
            video.setStatus("PROCESSING");
            video.setProgress(10);
            videoRepository.saveAndFlush(video);

            ProcessingLog log = new ProcessingLog();
            log.setVideo(video);
            log.setAction("Started");
            processingLogRepository.saveAndFlush(log);

            File uploadsFolder = new File(uploadDir);
            File inputFile = new File(uploadsFolder, storedName);
            File tempFile = new File(uploadsFolder, "temp_" + storedName);

            if (uploadsFolder.exists() && inputFile.exists()) {
                // Construct the FFmpeg arguments dynamically based on selected editing features
                List<String> commandArgs = new ArrayList<>();
                commandArgs.add(ffmpegPath);
                commandArgs.add("-y");
                commandArgs.add("-i");
                commandArgs.add(inputFile.getAbsolutePath());

                List<String> videoFilters = new ArrayList<>();

                // Apply resolution resizing if requested
                if ("Compress".equalsIgnoreCase(category)) {
                    int width = 640;
                    if ("480".equals(resolution)) {
                        width = 854;
                    } else if ("2k".equals(resolution)) {
                        width = 2560;
                    } else if ("4k".equals(resolution)) {
                        width = 3840;
                    }
                    videoFilters.add("scale=" + width + ":-2");
                }

                // Apply text watermark
                if ("Watermark".equalsIgnoreCase(category)) {
                    videoFilters.add("drawtext=text='STREAMFLOW':x=w-tw-10:y=10:fontsize=24:fontcolor=white:box=1:boxcolor=black@0.5");
                }

                // Apply hue color filter shift
                if ("Apply Filter".equalsIgnoreCase(category) || "Filter".equalsIgnoreCase(category)) {
                    videoFilters.add("hue=h=90:s=1");
                }

                if (!videoFilters.isEmpty()) {
                    commandArgs.add("-vf");
                    commandArgs.add(String.join(",", videoFilters));
                }

                // Apply 2x playback speed changes for both audio and video streams
                if ("Speed Up".equalsIgnoreCase(category)) {
                    commandArgs.add("-filter_complex");
                    commandArgs.add("[0:v]setpts=0.5*PTS[v];[0:a]atempo=2.0[a]");
                    commandArgs.add("-map");
                    commandArgs.add("[v]");
                    commandArgs.add("-map");
                    commandArgs.add("[a]");
                }

                // Adjust video frame rate (FPS)
                if (fps != null && (fps == 30 || fps == 60)) {
                    commandArgs.add("-r");
                    commandArgs.add(String.valueOf(fps));
                }

                // Add default standard codecs and quality configurations for fast processing
                commandArgs.add("-c:v");
                commandArgs.add("libx264");
                commandArgs.add("-preset");
                commandArgs.add("ultrafast");
                commandArgs.add("-c:a");
                commandArgs.add("aac");
                commandArgs.add(tempFile.getAbsolutePath());

                logger.debug("Executing FFmpeg command: {}", commandArgs);

                ProcessBuilder processBuilder = new ProcessBuilder(commandArgs);
                processBuilder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
                processBuilder.redirectError(ProcessBuilder.Redirect.DISCARD);
                Process process = processBuilder.start();

                // Incrementally update progress bar in database to show activity
                int currentProgress = 15;
                while (process.isAlive()) {
                    Thread.sleep(1000);
                    currentProgress = Math.min(95, currentProgress + 10);
                    video.setProgress(currentProgress);
                    videoRepository.saveAndFlush(video);
                }

                int exitCode = process.waitFor();
                if (exitCode == 0 && tempFile.exists()) {
                    // Replace original file with the processed version
                    if (inputFile.exists()) {
                        inputFile.delete();
                    }
                    tempFile.renameTo(inputFile);

                    video.setProgress(100);
                    video.setStatus("COMPLETED");
                    videoRepository.saveAndFlush(video);

                    logger.info("Successfully completed processing video ID: {}", videoId);

                    ProcessingLog completedLog = new ProcessingLog();
                    completedLog.setVideo(video);
                    completedLog.setAction("Completed");
                    processingLogRepository.saveAndFlush(completedLog);
                } else {
                    logger.warn("FFmpeg failed to process video ID: {} (exit code: {})", videoId, exitCode);
                    if (tempFile.exists()) {
                        tempFile.delete();
                    }
                    video.setStatus("FAILED");
                    videoRepository.saveAndFlush(video);

                    ProcessingLog failedLog = new ProcessingLog();
                    failedLog.setVideo(video);
                    failedLog.setAction("Failed");
                    processingLogRepository.saveAndFlush(failedLog);
                }
            } else {
                // Fallback mock simulation if paths are missing or not local (useful for local development testing)
                logger.info("Mock-processing video ID: {} (file or paths not found on disk)", videoId);
                Thread.sleep(2000);
                video.setProgress(100);
                video.setStatus("COMPLETED");
                videoRepository.saveAndFlush(video);
            }
        } catch (Exception e) {
            logger.error("Exception occurred while processing video ID: {}", videoId, e);
            try {
                video.setStatus("FAILED");
                videoRepository.saveAndFlush(video);
            } catch (Exception dbEx) {
                logger.error("Failed to transition status to FAILED for video ID: {}", videoId, dbEx);
            }
        }
    }
}
