package com.mca.video.controller;

import com.mca.video.dto.VideoDto;
import com.mca.video.model.ProcessType;
import com.mca.video.model.Queue;
import com.mca.video.model.User;
import com.mca.video.model.Video;
import com.mca.video.repository.ProcessTypeRepository;
import com.mca.video.repository.QueueRepository;
import com.mca.video.repository.UserRepository;
import com.mca.video.repository.VideoRepository;
import com.mca.video.service.QueueService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/**
 * Controller managing primary user dashboard functions, video uploads, 
 * queue status retrieval, and general queue control operations.
 */
@Controller
@RequestMapping("/app")
@Transactional
public class AppController {

    private static final Logger logger = LoggerFactory.getLogger(AppController.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private QueueRepository queueRepository;

    @Autowired
    private ProcessTypeRepository processTypeRepository;

    @Autowired
    private QueueService queueService;

    @Value("${streamflow.upload-dir}")
    private String uploadDir;

    /**
     * Renders the user dashboard containing overview statistics and queue details.
     */
    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        Integer userId = (Integer) session.getAttribute("userId");
        boolean isAdmin = "ADMIN".equals(session.getAttribute("role"));

        logger.debug("Accessing dashboard. UserID: {}, IsAdmin: {}", userId, isAdmin);

        model.addAttribute("stats", getStatsString(session));
        model.addAttribute("processTypes", getProcessTypeNames());
        model.addAttribute("isQueueActive", queueService.isActive());

        List<Video> videos = isAdmin
                ? videoRepository.findAllVideosWithQueuePosition()
                : videoRepository.findVideosWithQueuePositionByUserId(userId);
        model.addAttribute("videos", mapToVideoDtoList(videos));

        return "dashboard";
    }

    /**
     * Renders the videos listing page.
     */
    @GetMapping("/videos")
    public String videos(HttpSession session, Model model) {
        Integer userId = (Integer) session.getAttribute("userId");
        boolean isAdmin = "ADMIN".equals(session.getAttribute("role"));

        logger.debug("Viewing videos page. UserID: {}, IsAdmin: {}", userId, isAdmin);

        model.addAttribute("processTypes", getProcessTypeNames());
        model.addAttribute("isQueueActive", queueService.isActive());

        List<Video> videos = isAdmin
                ? videoRepository.findAllVideosWithQueuePosition()
                : videoRepository.findVideosWithQueuePositionByUserId(userId);
        model.addAttribute("videos", mapToVideoDtoList(videos));

        return "videos";
    }

    /**
     * Renders the video upload form.
     */
    @GetMapping("/upload")
    public String uploadPage(Model model) {
        model.addAttribute("processTypes", getProcessTypeNames());
        model.addAttribute("isQueueActive", queueService.isActive());
        return "upload";
    }

    /**
     * Renders the administrative queue manager dashboard view.
     */
    @GetMapping("/queue")
    public String queue(HttpSession session, Model model) {
        boolean isAdmin = "ADMIN".equals(session.getAttribute("role"));
        if (!isAdmin) {
            logger.warn("Unauthorized attempt to access queue management page. User role was not ADMIN.");
            return "redirect:/app/dashboard";
        }

        List<Video> videos = videoRepository.findAllVideosWithQueuePosition();
        model.addAttribute("videos", mapToVideoDtoList(videos));
        model.addAttribute("isQueueActive", queueService.isActive());

        return "queue";
    }

    /**
     * Handles uploading and registering a video to the system database queue.
     */
    @PostMapping("/upload")
    public String upload(@RequestParam("name") String videoName,
                         @RequestParam("category") String category,
                         @RequestParam(value = "resolution", required = false) String resolution,
                         @RequestParam(value = "fps", required = false) String fpsParam,
                         @RequestParam("file") MultipartFile file,
                         HttpSession session) throws Exception {

        logger.info("Initializing video upload for '{}' under action category '{}'.", videoName, category);

        if (file.isEmpty()) {
            logger.warn("Upload rejected: Selected file payload was empty.");
            throw new RuntimeException("Choose a video file");
        }

        String original = file.getOriginalFilename();
        if (original == null) {
            logger.warn("Upload rejected: Selected file did not have a valid filename structure.");
            throw new RuntimeException("Invalid file name");
        }
        original = Paths.get(original).getFileName().toString();

        if (!original.toLowerCase().matches(".*\\.(mp4|webm|ogg|mov|avi)$")) {
            logger.warn("Upload rejected: File extension for '{}' is not supported.", original);
            throw new RuntimeException("Only video files are allowed");
        }

        // Sanitize and save the file with a timestamp prefix to avoid naming collisions
        String storedName = System.currentTimeMillis() + "_" + original.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path uploadDirectory = Paths.get(uploadDir);
        Files.createDirectories(uploadDirectory);

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, uploadDirectory.resolve(storedName));
        }

        Integer fps = null;
        if ("Compress".equalsIgnoreCase(category)) {
            if (fpsParam != null && !fpsParam.trim().isEmpty()) {
                fps = Integer.parseInt(fpsParam.trim());
            }
        } else {
            resolution = null;
        }

        Integer userId = (Integer) session.getAttribute("userId");
        User user = userRepository.findById(userId).orElseThrow();

        Video video = new Video();
        video.setUser(user);
        video.setVideoName(videoName);
        video.setOriginalName(original);
        video.setStoredName(storedName);
        video.setCategory(category);
        video.setResolution(resolution);
        video.setFps(fps);
        video.setStatus("WAITING");
        video.setProgress(0);
        videoRepository.saveAndFlush(video);

        // Schedule in FIFO queue
        Queue queue = new Queue();
        queue.setVideo(video);
        queue.setPosition(queueRepository.findMaxPosition() + 1);
        queueRepository.saveAndFlush(queue);

        logger.info("Video '{}' uploaded successfully and scheduled at position {}.", original, queue.getPosition());

        return "redirect:/app/videos";
    }

    /**
     * Endpoint for issuing control commands to pause, start, resume, stop or skip processing.
     */
    @PostMapping("/control")
    public String control(@RequestParam("cmd") String cmd, HttpServletRequest request) {
        logger.info("Received execution control command: '{}'", cmd);

        if ("start".equals(cmd) || "resume".equals(cmd)) {
            queueService.startQueue();
        } else if ("pause".equals(cmd)) {
            queueService.pauseQueue();
        } else if ("stop".equals(cmd)) {
            queueService.stopQueue();
        } else if ("skip".equals(cmd)) {
            queueService.skipCurrentVideo();
        } else {
            logger.warn("Ignored unrecognized queue command: '{}'", cmd);
        }

        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/app/dashboard");
    }

    /**
     * Endpoint for dynamically registering a new processing capability dynamically.
     */
    @PostMapping("/add-process-type")
    public String addProcessType(@RequestParam("name") String name, HttpServletRequest request) {
        if (name != null && !name.trim().isEmpty()) {
            String trimmed = name.trim();
            if (processTypeRepository.findByName(trimmed).isEmpty()) {
                logger.info("Registering new processing action type: '{}'", trimmed);
                processTypeRepository.save(new ProcessType(trimmed));
            }
        }
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/app/dashboard");
    }

    /**
     * Handles deleting a video, which removes it from DB queue and cleans up files on disk.
     */
    @PostMapping("/delete")
    public String delete(@RequestParam("id") Integer videoId, HttpSession session, HttpServletRequest request) throws Exception {
        Integer userId = (Integer) session.getAttribute("userId");
        boolean isAdmin = "ADMIN".equals(session.getAttribute("role"));

        Optional<Video> videoOpt = videoRepository.findById(videoId);
        if (videoOpt.isPresent()) {
            Video video = videoOpt.get();
            if (isAdmin || video.getUser().getUserId().equals(userId)) {
                logger.info("Deleting video ID: {} ('{}')", videoId, video.getVideoName());

                // Delete file from disk
                Path filePath = Paths.get(uploadDir).resolve(video.getStoredName());
                Files.deleteIfExists(filePath);

                // Cascade deletes matching Queue record in database automatically
                videoRepository.delete(video);
                logger.info("Successfully deleted video ID: {} and its disk files.", videoId);
            } else {
                logger.warn("Unauthorized delete attempt on video ID: {} by user ID: {}", videoId, userId);
            }
        }

        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/app/videos");
    }

    /**
     * JSON status API for retrieving active processing progress dynamically in real-time.
     */
    @GetMapping(value = "/progress-api", produces = "application/json")
    @ResponseBody
    public Map<String, Object> progressApi(HttpSession session) {
        Map<String, Object> response = new HashMap<>();
        response.put("active", queueService.isActive());

        Map<String, Object> stats = new HashMap<>();
        Integer userId = (Integer) session.getAttribute("userId");
        boolean isAdmin = "ADMIN".equals(session.getAttribute("role"));

        for (String statusName : new String[]{"ALL", "WAITING", "PROCESSING", "COMPLETED", "FAILED"}) {
            long count = isAdmin
                    ? (statusName.equals("ALL") ? videoRepository.count() : videoRepository.countByStatus(statusName))
                    : (statusName.equals("ALL") ? videoRepository.countByUser_UserId(userId) : videoRepository.countByUser_UserIdAndStatus(userId, statusName));
            stats.put(statusName, count);
        }
        stats.put("USERS", userRepository.count());
        response.put("stats", stats);

        List<Video> videos = isAdmin
                ? videoRepository.findAllVideosWithQueuePosition()
                : videoRepository.findVideosWithQueuePositionByUserId(userId);
        response.put("videos", mapToVideoDtoList(videos));

        return response;
    }

    private String getStatsString(HttpSession session) {
        Integer userId = (Integer) session.getAttribute("userId");
        boolean isAdmin = "ADMIN".equals(session.getAttribute("role"));
        StringBuilder statsBuilder = new StringBuilder();

        for (String statusName : new String[]{"ALL", "WAITING", "PROCESSING", "COMPLETED", "FAILED"}) {
            long count = isAdmin
                    ? (statusName.equals("ALL") ? videoRepository.count() : videoRepository.countByStatus(statusName))
                    : (statusName.equals("ALL") ? videoRepository.countByUser_UserId(userId) : videoRepository.countByUser_UserIdAndStatus(userId, statusName));
            statsBuilder.append(statusName).append(':').append(count).append(';');
        }
        return statsBuilder.toString();
    }

    private List<String> getProcessTypeNames() {
        return processTypeRepository.findAllByOrderByNameAsc().stream()
                .map(ProcessType::getName)
                .toList();
    }

    private List<VideoDto> mapToVideoDtoList(List<Video> videos) {
        return videos.stream()
                .map(this::mapToVideoDto)
                .toList();
    }

    private VideoDto mapToVideoDto(Video video) {
        VideoDto videoDto = new VideoDto();
        videoDto.id = video.getVideoId();
        videoDto.videoName = video.getVideoName();
        videoDto.storedName = video.getStoredName();
        videoDto.category = video.getCategory();
        videoDto.status = video.getStatus();
        videoDto.progress = video.getProgress();
        videoDto.ownerName = video.getUser().getUsername();
        videoDto.position = (video.getQueue() != null) ? String.valueOf(video.getQueue().getPosition()) : "-";
        return videoDto;
    }
}
