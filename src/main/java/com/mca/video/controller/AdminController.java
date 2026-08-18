package com.mca.video.controller;

import com.mca.video.dto.UserDto;
import com.mca.video.dto.VideoDto;
import com.mca.video.model.User;
import com.mca.video.model.Video;
import com.mca.video.repository.ProcessTypeRepository;
import com.mca.video.repository.QueueRepository;
import com.mca.video.repository.UserRepository;
import com.mca.video.repository.VideoRepository;
import com.mca.video.service.QueueService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/**
 * Controller handling admin dashboard operations, user status toggling,
 * account deletion, individual video removals, and queue controls.
 */
@Controller
@RequestMapping("/admin")
@Transactional
public class AdminController {

    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);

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
     * Renders the administrative dashboard showing statistical metrics,
     * the list of active users, and all uploaded videos.
     */
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        logger.debug("Accessing administrator dashboard.");
        
        model.addAttribute("stats", getStatsString());
        model.addAttribute("usersList", getUsersList());
        model.addAttribute("videos", getVideosList());
        model.addAttribute("isQueueActive", queueService.isActive());
        
        return "admin_dashboard";
    }

    /**
     * Handles administrative queue operations to start, pause, stop, or skip video processing.
     */
    @PostMapping("/control")
    public String control(@RequestParam("cmd") String cmd, HttpServletRequest request) {
        logger.info("Admin issued queue control command: '{}'", cmd);

        if ("start".equals(cmd) || "resume".equals(cmd)) {
            queueService.startQueue();
        } else if ("pause".equals(cmd)) {
            queueService.pauseQueue();
        } else if ("stop".equals(cmd)) {
            queueService.stopQueue();
        } else if ("skip".equals(cmd)) {
            queueService.skipCurrentVideo();
        } else {
            logger.warn("Admin ignored unrecognized queue control command: '{}'", cmd);
        }

        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/admin/dashboard");
    }

    /**
     * Toggles the active status of a regular user, disabling or enabling their login ability.
     */
    @PostMapping("/toggle-user")
    public String toggleUser(@RequestParam("userId") Integer userId) {
        userRepository.findById(userId).ifPresent(user -> {
            if (!"admin".equals(user.getUsername())) {
                boolean nextActiveState = !user.getActive();
                user.setActive(nextActiveState);
                userRepository.save(user);
                logger.info("Admin toggled active state of user '{}' (ID: {}) to {}.", user.getUsername(), userId, nextActiveState);
            } else {
                logger.warn("Admin attempted to toggle the status of the master admin user. Operation blocked.");
            }
        });
        return "redirect:/admin/dashboard";
    }

    /**
     * Deletes a user account from the system along with their associated videos and disk files.
     */
    @PostMapping("/delete-user")
    public String deleteUser(@RequestParam("userId") Integer userId) throws Exception {
        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (!"admin".equals(user.getUsername())) {
                logger.info("Admin initiated deletion of user account '{}' (ID: {}).", user.getUsername(), userId);
                
                // Delete user's files from disk
                List<Video> userVideos = videoRepository.findByUser_UserId(userId);
                for (Video video : userVideos) {
                    Path filePath = Paths.get(uploadDir).resolve(video.getStoredName());
                    Files.deleteIfExists(filePath);
                }
                
                // Cascade delete user in DB (which cleans up videos & queue automatically)
                userRepository.delete(user);
                logger.info("Successfully deleted user '{}' and all their associated resources.", user.getUsername());
            } else {
                logger.warn("Blocked attempt to delete master admin account.");
            }
        }
        return "redirect:/admin/dashboard";
    }

    /**
     * Deletes a single video, removing it from database and disk.
     */
    @PostMapping("/delete-video")
    public String deleteVideo(@RequestParam("id") Integer videoId) throws Exception {
        Optional<Video> videoOpt = videoRepository.findById(videoId);
        if (videoOpt.isPresent()) {
            Video video = videoOpt.get();
            logger.info("Admin deleting video ID: {} ('{}').", videoId, video.getVideoName());
            
            // Delete file from disk
            Path filePath = Paths.get(uploadDir).resolve(video.getStoredName());
            Files.deleteIfExists(filePath);
            
            // Delete video entity
            videoRepository.delete(video);
            logger.info("Successfully deleted video ID: {} and its disk files.", videoId);
        }
        return "redirect:/admin/dashboard";
    }

    /**
     * Endpoint returning live application progress statistics as JSON.
     */
    @GetMapping(value = "/progress-api", produces = "application/json")
    @ResponseBody
    public Map<String, Object> progressApi() {
        Map<String, Object> response = new HashMap<>();
        response.put("active", queueService.isActive());
        response.put("stats", getStatsMap());
        response.put("users", getUsersList());
        response.put("videos", getVideosList());
        return response;
    }

    private String getStatsString() {
        StringBuilder statsBuilder = new StringBuilder();
        for (String statusName : new String[]{"ALL", "WAITING", "PROCESSING", "COMPLETED", "FAILED"}) {
            long count = statusName.equals("ALL") ? videoRepository.count() : videoRepository.countByStatus(statusName);
            statsBuilder.append(statusName).append(':').append(count).append(';');
        }
        statsBuilder.append("USERS").append(':').append(userRepository.count()).append(';');
        return statsBuilder.toString();
    }

    private Map<String, Object> getStatsMap() {
        Map<String, Object> stats = new HashMap<>();
        for (String statusName : new String[]{"ALL", "WAITING", "PROCESSING", "COMPLETED", "FAILED"}) {
            long count = statusName.equals("ALL") ? videoRepository.count() : videoRepository.countByStatus(statusName);
            stats.put(statusName, count);
        }
        stats.put("USERS", userRepository.count());
        return stats;
    }

    private List<UserDto> getUsersList() {
        List<User> users = userRepository.findAllByOrderByUsernameAsc();
        List<UserDto> dtos = new ArrayList<>();
        for (User user : users) {
            int videoCount = (int) videoRepository.countByUser_UserId(user.getUserId());
            dtos.add(new UserDto(user.getUserId(), user.getUsername(), user.getEmail(), user.getRole(), user.getActive(), user.getCreatedAt(), videoCount));
        }
        return dtos;
    }

    private List<VideoDto> getVideosList() {
        List<Video> videos = videoRepository.findAllVideosWithQueuePosition();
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
