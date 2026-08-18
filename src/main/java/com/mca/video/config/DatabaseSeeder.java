package com.mca.video.config;

import com.mca.video.model.ProcessType;
import com.mca.video.model.User;
import com.mca.video.repository.ProcessTypeRepository;
import com.mca.video.repository.UserRepository;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Runner component that seeds the database with initial configuration values 
 * and default user accounts upon application startup.
 */
@Component
public class DatabaseSeeder implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseSeeder.class);

    @Autowired
    private ProcessTypeRepository processTypeRepository;

    @Autowired
    private UserRepository userRepository;

    @Value("${streamflow.upload-dir}")
    private String uploadDir;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        logger.info("Starting database seeding and initialization sequence.");

        // Make sure the upload folder exists on disk
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            boolean created = dir.mkdirs();
            if (created) {
                logger.info("Created local video uploads directory at: {}", uploadDir);
            } else {
                logger.warn("Could not create local video uploads directory at: {}", uploadDir);
            }
        }

        // Seed default video processing actions if not present
        List<String> defaultTypes = Arrays.asList("Encode", "Compress", "Speed Up", "Watermark", "Apply Filter");
        for (String typeName : defaultTypes) {
            Optional<ProcessType> existing = processTypeRepository.findByName(typeName);
            if (existing.isEmpty()) {
                processTypeRepository.save(new ProcessType(typeName));
                logger.info("Seeded default process type: '{}'", typeName);
            }
        }

        // Ensure default administrator account is registered
        String adminPasswordHash = BCrypt.hashpw("Admin@123", BCrypt.gensalt());
        Optional<User> adminOpt = userRepository.findByUsername("admin");
        
        if (adminOpt.isPresent()) {
            User admin = adminOpt.get();
            admin.setPassword(adminPasswordHash);
            admin.setRole("ADMIN");
            userRepository.save(admin);
            logger.info("Updated existing administrator password hash.");
        } else {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(adminPasswordHash);
            admin.setRole("ADMIN");
            admin.setEmail("admin@videoqueue.local");
            admin.setActive(true);
            userRepository.save(admin);
            logger.info("Created default system administrator account ('admin').");
        }

        logger.info("Database initialization sequence completed successfully.");
    }
}
