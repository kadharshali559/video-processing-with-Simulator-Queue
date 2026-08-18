package com.mca.video.controller;

import com.mca.video.model.User;
import com.mca.video.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Controller handling user authentication, sign-ups, logins, and session management.
 */
@Controller
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private UserRepository userRepository;

    /**
     * Redirects the root path to the login screen.
     */
    @GetMapping("/")
    public String root() {
        return "redirect:/login";
    }

    /**
     * Renders the login page view.
     */
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    /**
     * Renders the registration page view.
     */
    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    /**
     * Invalidates the user session and redirects to the login screen.
     */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        if (session != null) {
            String username = (String) session.getAttribute("username");
            logger.info("User session invalidated for user: '{}'", username);
            session.invalidate();
        }
        return "redirect:/login";
    }

    /**
     * Handles sign-up requests, checks for duplicate accounts, hashes passwords,
     * and persists new users with the USER role.
     */
    @PostMapping("/register")
    public String register(@RequestParam("username") String username,
                           @RequestParam("email") String email,
                           @RequestParam("password") String password) {
        
        username = username.trim();
        email = email.trim();

        logger.info("Handling account registration for username: '{}', email: '{}'", username, email);

        if (username.length() < 3 || password.length() < 6) {
            logger.warn("Registration rejected: Username/password length constraints not met.");
            return "redirect:/register?error=" + encode("Username must be 3+ characters and password 6+ characters.");
        }

        // Validate duplicates
        if (userRepository.findByUsername(username).isPresent() || userRepository.findByEmail(email).isPresent()) {
            logger.warn("Registration rejected: Username '{}' or email '{}' already in use.", username, email);
            return "redirect:/register?error=" + encode("That username or email is already registered.");
        }

        try {
            User user = new User();
            user.setUsername(username);
            user.setEmail(email);
            user.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()));
            user.setRole("USER");
            user.setActive(true);
            userRepository.save(user);
            
            logger.info("Successfully registered account for user: '{}'", username);
            return "redirect:/login?msg=" + encode("Account created. Please sign in.");
        } catch (Exception e) {
            logger.error("Exception occurred during database storage for registration of user: '{}'", username, e);
            return "redirect:/register?error=" + encode("Database unavailable.");
        }
    }

    /**
     * Validates credentials and initializes the session variables for valid users.
     */
    @PostMapping("/login")
    public String login(@RequestParam("username") String username,
                        @RequestParam("password") String password,
                        HttpSession session) {
        
        username = username.trim();
        logger.info("Handling login attempt for user: '{}'", username);
        
        Optional<User> userOpt = userRepository.findByUsernameAndActive(username, true);

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (BCrypt.checkpw(password, user.getPassword())) {
                session.setAttribute("userId", user.getUserId());
                session.setAttribute("role", user.getRole());
                session.setAttribute("username", user.getUsername());

                logger.info("Successful login for user: '{}' (Role: {})", username, user.getRole());

                if ("ADMIN".equals(user.getRole())) {
                    return "redirect:/admin/dashboard";
                } else {
                    return "redirect:/app/dashboard";
                }
            } else {
                logger.warn("Failed login attempt for user: '{}' (Invalid password)", username);
            }
        } else {
            logger.warn("Failed login attempt for user: '{}' (User not found or inactive)", username);
        }

        return "redirect:/login?error=" + encode("Invalid username or password.");
    }

    private String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
