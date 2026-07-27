package com.mca.video.web;

import com.mca.video.util.Db;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/admin/*")
public class AdminServlet extends HttpServlet {
  
  private boolean checkAdmin(HttpServletRequest r, HttpServletResponse s) throws IOException {
    HttpSession session = r.getSession(false);
    if (session == null || !"ADMIN".equals(session.getAttribute("role"))) {
      s.sendError(HttpServletResponse.SC_FORBIDDEN, "Access Denied");
      return false;
    }
    return true;
  }

  protected void doGet(HttpServletRequest r, HttpServletResponse s) throws IOException, ServletException {
    if (!checkAdmin(r, s)) return;
    try {
      String a = r.getPathInfo();
      if ("/progress-api".equals(a)) {
        progressApi(r, s);
        return;
      }
      if ("/dashboard".equals(a)) {
        r.setAttribute("stats", stats(r));
        r.setAttribute("usersList", getUsersList());
        r.setAttribute("videos", getAllVideos());
        r.getRequestDispatcher("/WEB-INF/admin_dashboard.jsp").forward(r, s);
      } else {
        s.sendRedirect("dashboard");
      }
    } catch (Exception e) {
      throw new ServletException(e);
    }
  }

  protected void doPost(HttpServletRequest r, HttpServletResponse s) throws IOException, ServletException {
    if (!checkAdmin(r, s)) return;
    try {
      String a = r.getPathInfo();
      if ("/control".equals(a)) {
        control(r);
      } else if ("/toggle-user".equals(a)) {
        toggleUser(r);
      } else if ("/delete-user".equals(a)) {
        deleteUser(r);
      } else if ("/delete-video".equals(a)) {
        deleteVideo(r);
      }
      String ref = r.getHeader("Referer");
      s.sendRedirect(ref != null ? ref : "dashboard");
    } catch (Exception e) {
      throw new ServletException(e);
    }
  }

  private void control(HttpServletRequest r) throws Exception {
    String cmd = r.getParameter("cmd");
    try (Connection c = Db.get(); Statement s = c.createStatement()) {
      if ("start".equals(cmd) || "resume".equals(cmd)) {
        QueueProcessor.active = true;
        s.executeUpdate("UPDATE videos SET status='PROCESSING' WHERE status='PAUSED'");
      } else if ("pause".equals(cmd)) {
        QueueProcessor.active = false;
        s.executeUpdate("UPDATE videos SET status='PAUSED' WHERE status='PROCESSING'");
      } else if ("stop".equals(cmd)) {
        QueueProcessor.active = false;
        s.executeUpdate("UPDATE videos SET status='WAITING', progress=0 WHERE status IN ('PROCESSING','PAUSED')");
      } else if ("skip".equals(cmd)) {
        s.executeUpdate("UPDATE videos SET status='SKIPPED' WHERE status='PROCESSING'");
      }
    }
  }

  private void toggleUser(HttpServletRequest r) throws Exception {
    int userId = Integer.parseInt(r.getParameter("userId"));
    try (Connection c = Db.get(); PreparedStatement p = c.prepareStatement("UPDATE users SET active = NOT active WHERE user_id = ? AND username != 'admin'")) {
      p.setInt(1, userId);
      p.executeUpdate();
    }
  }

  private void deleteUser(HttpServletRequest r) throws Exception {
    int userId = Integer.parseInt(r.getParameter("userId"));
    try (Connection c = Db.get()) {
      // Find all stored video names for this user first
      List<String> filesToDelete = new ArrayList<>();
      try (PreparedStatement p = c.prepareStatement("SELECT stored_name FROM videos WHERE user_id = ?")) {
        p.setInt(1, userId);
        try (ResultSet rs = p.executeQuery()) {
          while (rs.next()) {
            filesToDelete.add(rs.getString("stored_name"));
          }
        }
      }
      
      // Delete user (cascades to delete videos from DB)
      try (PreparedStatement p = c.prepareStatement("DELETE FROM users WHERE user_id = ? AND username != 'admin'")) {
        p.setInt(1, userId);
        p.executeUpdate();
      }
      
      // Delete their files from disk
      Path dir = Paths.get("C:/StreamFlow_uploads");
      for (String file : filesToDelete) {
        Files.deleteIfExists(dir.resolve(file));
      }
    }
  }

  private void deleteVideo(HttpServletRequest r) throws Exception {
    int videoId = Integer.parseInt(r.getParameter("id"));
    try (Connection c = Db.get()) {
      String storedName = null;
      try (PreparedStatement p = c.prepareStatement("SELECT stored_name FROM videos WHERE video_id = ?")) {
        p.setInt(1, videoId);
        try (ResultSet rs = p.executeQuery()) {
          if (rs.next()) storedName = rs.getString("stored_name");
        }
      }
      if (storedName != null) {
        try (PreparedStatement p = c.prepareStatement("DELETE FROM videos WHERE video_id = ?")) {
          p.setInt(1, videoId);
          p.executeUpdate();
        }
        Files.deleteIfExists(Paths.get("C:/StreamFlow_uploads").resolve(storedName));
      }
    }
  }

  private String stats(HttpServletRequest r) throws Exception {
    StringBuilder b = new StringBuilder();
    try (Connection c = Db.get(); Statement s = c.createStatement()) {
      // 1. Queue stats
      for (String x : new String[]{"ALL", "WAITING", "PROCESSING", "COMPLETED", "FAILED"}) {
        String q = "SELECT count(*) FROM videos" + (x.equals("ALL") ? "" : " WHERE status='" + x + "'");
        ResultSet z = s.executeQuery(q);
        z.next();
        b.append(x).append(':').append(z.getInt(1)).append(';');
      }
      // 2. User stats
      ResultSet z = s.executeQuery("SELECT count(*) FROM users");
      z.next();
      b.append("USERS").append(':').append(z.getInt(1)).append(';');
    }
    return b.toString();
  }

  private List<UserDTO> getUsersList() throws Exception {
    List<UserDTO> list = new ArrayList<>();
    String sql = "SELECT u.user_id, u.username, u.email, u.role, u.active, u.created_at, COUNT(v.video_id) AS video_count " +
                 "FROM users u LEFT JOIN videos v ON u.user_id = v.user_id " +
                 "GROUP BY u.user_id ORDER BY u.username";
    try (Connection c = Db.get(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
      while (rs.next()) {
        UserDTO u = new UserDTO();
        u.userId = rs.getInt("user_id");
        u.username = rs.getString("username");
        u.email = rs.getString("email");
        u.role = rs.getString("role");
        u.active = rs.getBoolean("active");
        u.createdAt = rs.getTimestamp("created_at");
        u.videoCount = rs.getInt("video_count");
        list.add(u);
      }
    }
    return list;
  }

  private List<VideoDTO> getAllVideos() throws Exception {
    List<VideoDTO> list = new ArrayList<>();
    String sql = "SELECT v.*, u.username, q.position FROM videos v " +
                 "JOIN users u ON v.user_id = u.user_id " +
                 "LEFT JOIN queue q ON q.video_id = v.video_id " +
                 "ORDER BY q.position";
    try (Connection c = Db.get(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery(sql)) {
      while (rs.next()) {
        VideoDTO v = new VideoDTO();
        v.id = rs.getInt("video_id");
        v.videoName = rs.getString("video_name");
        v.storedName = rs.getString("stored_name");
        v.category = rs.getString("category");
        v.status = rs.getString("status");
        v.progress = rs.getInt("progress");
        v.ownerName = rs.getString("username");
        v.position = rs.getString("position") != null ? rs.getString("position") : "-";
        list.add(v);
      }
    }
    return list;
  }

  private void progressApi(HttpServletRequest r, HttpServletResponse s) throws Exception {
    s.setContentType("application/json");
    PrintWriter out = s.getWriter();
    out.print("{");
    out.print("\"active\":" + QueueProcessor.active + ",");
    out.print("\"stats\":" + statsJson() + ",");
    
    // Output Users List
    out.print("\"users\":[");
    List<UserDTO> users = getUsersList();
    for (int i = 0; i < users.size(); i++) {
      if (i > 0) out.print(",");
      UserDTO u = users.get(i);
      out.print(String.format("{\"id\":%d,\"username\":\"%s\",\"email\":\"%s\",\"role\":\"%s\",\"active\":%b,\"videoCount\":%d}",
        u.userId, u.username.replace("\"", "\\\""), u.email.replace("\"", "\\\""), u.role, u.active, u.videoCount));
    }
    out.print("],");

    // Output Videos List
    out.print("\"videos\":[");
    List<VideoDTO> videos = getAllVideos();
    for (int i = 0; i < videos.size(); i++) {
      if (i > 0) out.print(",");
      VideoDTO v = videos.get(i);
      out.print(String.format("{\"id\":%d,\"status\":\"%s\",\"progress\":%d,\"position\":\"%s\",\"stored_name\":\"%s\",\"video_name\":\"%s\",\"category\":\"%s\",\"owner\":\"%s\"}",
        v.id, v.status, v.progress, v.position, v.storedName.replace("\"", "\\\""), v.videoName.replace("\"", "\\\""),
        v.category != null ? v.category.replace("\"", "\\\"") : "", v.ownerName.replace("\"", "\\\"")));
    }
    out.print("]");
    out.print("}");
  }

  private String statsJson() throws Exception {
    StringBuilder b = new StringBuilder();
    b.append("{");
    try (Connection c = Db.get(); Statement s = c.createStatement()) {
      boolean first = true;
      for (String x : new String[]{"ALL", "WAITING", "PROCESSING", "COMPLETED", "FAILED"}) {
        String q = "SELECT count(*) FROM videos" + (x.equals("ALL") ? "" : " WHERE status='" + x + "'");
        ResultSet z = s.executeQuery(q);
        z.next();
        if (!first) b.append(",");
        b.append("\"").append(x).append("\":").append(z.getInt(1));
        first = false;
      }
      ResultSet z = s.executeQuery("SELECT count(*) FROM users");
      z.next();
      b.append(",\"USERS\":").append(z.getInt(1));
    }
    b.append("}");
    return b.toString();
  }

  // Nested static data transfer objects
  public static class UserDTO {
    public int userId;
    public String username;
    public String email;
    public String role;
    public boolean active;
    public Timestamp createdAt;
    public int videoCount;
  }

  public static class VideoDTO {
    public int id;
    public String videoName;
    public String storedName;
    public String category;
    public String status;
    public int progress;
    public String ownerName;
    public String position;
  }
}
