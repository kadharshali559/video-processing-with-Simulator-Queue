package com.mca.video.web;

import com.mca.video.util.Db;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;
import javax.servlet.*;
import javax.servlet.annotation.WebListener;
import java.util.concurrent.*;

@WebListener
public class AppListener implements ServletContextListener {
  private ScheduledExecutorService service;

  public void contextInitialized(ServletContextEvent e) {
    // Ensure persistent storage directory exists
    java.io.File uploadDir = new java.io.File("C:/StreamFlow_uploads");
    if (!uploadDir.exists()) {
      uploadDir.mkdirs();
    }

    try (Connection c = Db.get(); Statement s = c.createStatement()) {
      s.executeUpdate("CREATE TABLE IF NOT EXISTS process_types (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(50) NOT NULL UNIQUE)");
      s.executeUpdate("INSERT IGNORE INTO process_types (name) VALUES ('Encode'), ('Compress'), ('Speed Up'), ('Watermark'), ('Apply Filter')");
      
      try (ResultSet rs = s.executeQuery("SHOW COLUMNS FROM videos LIKE 'resolution'")) {
        if (!rs.next()) {
          s.executeUpdate("ALTER TABLE videos ADD COLUMN resolution VARCHAR(20) DEFAULT NULL");
        }
      }
      try (ResultSet rs = s.executeQuery("SHOW COLUMNS FROM videos LIKE 'fps'")) {
        if (!rs.next()) {
          s.executeUpdate("ALTER TABLE videos ADD COLUMN fps INT DEFAULT NULL");
        }
      }

      // Seed/update the default admin password to admin123
      String newAdminPasswordHash = BCrypt.hashpw("admin123", BCrypt.gensalt());
      try (PreparedStatement checkAdmin = c.prepareStatement("SELECT user_id FROM users WHERE username = 'admin'")) {
        try (ResultSet rs = checkAdmin.executeQuery()) {
          if (rs.next()) {
            try (PreparedStatement updateAdmin = c.prepareStatement("UPDATE users SET password = ?, role = 'ADMIN' WHERE username = 'admin'")) {
              updateAdmin.setString(1, newAdminPasswordHash);
              updateAdmin.executeUpdate();
            }
          } else {
            try (PreparedStatement insertAdmin = c.prepareStatement("INSERT INTO users(username,password,role,email) VALUES (?,?,'ADMIN','admin@videoqueue.local')")) {
              insertAdmin.setString(1, "admin");
              insertAdmin.setString(2, newAdminPasswordHash);
              insertAdmin.executeUpdate();
            }
          }
        }
      }
    } catch (Exception ex) {
      ex.printStackTrace();
    }

    QueueProcessor.uploadsDir = "C:/StreamFlow_uploads";
    service = Executors.newSingleThreadScheduledExecutor();
    service.scheduleWithFixedDelay(new QueueProcessor(), 5, 5, TimeUnit.SECONDS);
  }

  public void contextDestroyed(ServletContextEvent e) {
    if (service != null) {
      service.shutdownNow();
    }
  }
}
