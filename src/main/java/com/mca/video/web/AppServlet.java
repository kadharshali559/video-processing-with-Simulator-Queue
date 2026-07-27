package com.mca.video.web;

import com.mca.video.util.Db;
import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@WebServlet("/app/*") @MultipartConfig(maxFileSize=524288000)
public class AppServlet extends HttpServlet {
  protected void doGet(HttpServletRequest r, HttpServletResponse s) throws IOException, ServletException {
    try {
      r.setAttribute("processTypes", getProcessTypes());
      String a=r.getPathInfo();
      if ("/progress-api".equals(a)) {
        progressApi(r, s);
        return;
      }
      if ("/dashboard".equals(a)) { r.setAttribute("stats",stats(r)); r.setAttribute("videos",videos(r)); r.getRequestDispatcher("/WEB-INF/dashboard.jsp").forward(r,s); }
      else if ("/videos".equals(a)) { r.setAttribute("videos",videos(r)); r.getRequestDispatcher("/WEB-INF/videos.jsp").forward(r,s); }
      else if ("/queue".equals(a) && admin(r)) { r.setAttribute("videos",videos(r)); r.getRequestDispatcher("/WEB-INF/queue.jsp").forward(r,s); }
      else if ("/queue".equals(a)) s.sendError(403);
      else r.getRequestDispatcher("/WEB-INF/upload.jsp").forward(r,s);
    } catch (Exception e) { throw new ServletException(e); }
  }
  protected void doPost(HttpServletRequest r, HttpServletResponse s) throws IOException, ServletException {
    try {
      if ("/upload".equals(r.getPathInfo())) { upload(r); s.sendRedirect("videos"); return; }
      if ("/control".equals(r.getPathInfo())) { control(r); String ref = r.getHeader("Referer"); s.sendRedirect(ref != null ? ref : "dashboard"); return; }
      if ("/add-process-type".equals(r.getPathInfo())) { addProcessType(r); String ref = r.getHeader("Referer"); s.sendRedirect(ref != null ? ref : "dashboard"); return; }
      if ("/delete".equals(r.getPathInfo())) { delete(r); String ref = r.getHeader("Referer"); s.sendRedirect(ref != null ? ref : "videos"); return; }
      s.sendError(403);
    } catch (Exception e) { throw new ServletException(e); }
  }
  private void upload(HttpServletRequest r) throws Exception {
    Part f=r.getPart("file"); if(f==null || f.getSize()==0) throw new ServletException("Choose a video file");
    String original=Paths.get(f.getSubmittedFileName()).getFileName().toString();
    if(!original.toLowerCase().matches(".*\\.(mp4|webm|ogg|mov|avi)$")) throw new ServletException("Only video files are allowed");
    String stored=System.currentTimeMillis()+"_"+original.replaceAll("[^a-zA-Z0-9._-]","_");
    Path dir=Paths.get("C:/StreamFlow_uploads"); Files.createDirectories(dir);
    try(InputStream in=f.getInputStream()){ Files.copy(in,dir.resolve(stored)); }
    
    String category = r.getParameter("category");
    String resolution = null;
    Integer fps = null;
    if ("Compress".equalsIgnoreCase(category)) {
      resolution = r.getParameter("resolution");
      String fpsParam = r.getParameter("fps");
      if (fpsParam != null && !fpsParam.trim().isEmpty()) {
        fps = Integer.parseInt(fpsParam.trim());
      }
    }

    try(Connection c=Db.get()) {
      PreparedStatement p=c.prepareStatement("INSERT INTO videos(user_id,video_name,original_name,stored_name,category,resolution,fps) VALUES(?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS);
      p.setInt(1,(Integer)r.getSession().getAttribute("userId")); 
      p.setString(2,r.getParameter("name")); 
      p.setString(3,original); 
      p.setString(4,stored); 
      p.setString(5,category);
      p.setString(6,resolution);
      if (fps != null) {
        p.setInt(7, fps);
      } else {
        p.setNull(7, Types.INTEGER);
      }
      p.executeUpdate();
      
      ResultSet k=p.getGeneratedKeys(); k.next();
      PreparedStatement q=c.prepareStatement("INSERT INTO queue(video_id,position) VALUES(?,(SELECT COALESCE(MAX(position),0)+1 FROM (SELECT position FROM queue) q))"); q.setInt(1,k.getInt(1)); q.executeUpdate();
    }
  }
  private void control(HttpServletRequest r) throws Exception {
    String cmd=r.getParameter("cmd");
    try(Connection c=Db.get(); Statement s=c.createStatement()) {
      if("start".equals(cmd) || "resume".equals(cmd)) {
        QueueProcessor.active = true;
        s.executeUpdate("UPDATE videos SET status='PROCESSING' WHERE status='PAUSED'");
      } else if("pause".equals(cmd)) {
        QueueProcessor.active = false;
        s.executeUpdate("UPDATE videos SET status='PAUSED' WHERE status='PROCESSING'");
      } else if("stop".equals(cmd)) {
        QueueProcessor.active = false;
        s.executeUpdate("UPDATE videos SET status='WAITING', progress=0 WHERE status IN ('PROCESSING','PAUSED')");
      } else if("skip".equals(cmd)) {
        s.executeUpdate("UPDATE videos SET status='SKIPPED' WHERE status='PROCESSING'");
      }
    }
  }
  private void addProcessType(HttpServletRequest r) throws Exception {
    String name = r.getParameter("name");
    if (name != null && !name.trim().isEmpty()) {
      try (Connection c = Db.get(); PreparedStatement p = c.prepareStatement("INSERT IGNORE INTO process_types(name) VALUES(?)")) {
        p.setString(1, name.trim());
        p.executeUpdate();
      }
    }
  }
  private List<String> getProcessTypes() throws Exception {
    List<String> list = new ArrayList<>();
    try (Connection c = Db.get(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT name FROM process_types ORDER BY name")) {
      while (rs.next()) {
        list.add(rs.getString("name"));
      }
    }
    return list;
  }
  private boolean admin(HttpServletRequest r){ return "ADMIN".equals(r.getSession().getAttribute("role")); }
  private String stats(HttpServletRequest r) throws Exception { String where=admin(r)?"":" WHERE user_id="+r.getSession().getAttribute("userId"); StringBuilder b=new StringBuilder(); try(Connection c=Db.get();Statement s=c.createStatement()){for(String x:new String[]{"ALL","WAITING","PROCESSING","COMPLETED","FAILED"}){String q="SELECT count(*) FROM videos"+(x.equals("ALL")?where:(where.isEmpty()?" WHERE status='"+x+"'":where+" AND status='"+x+"'"));ResultSet z=s.executeQuery(q);z.next();b.append(x).append(':').append(z.getInt(1)).append(';');}} return b.toString(); }
  private ResultSet videos(HttpServletRequest r) throws Exception { Connection c=Db.get(); String q=admin(r)?"SELECT v.*,u.username,q.position FROM videos v JOIN users u ON v.user_id=u.user_id LEFT JOIN queue q ON q.video_id=v.video_id ORDER BY q.position":"SELECT v.*,u.username,q.position FROM videos v JOIN users u ON v.user_id=u.user_id LEFT JOIN queue q ON q.video_id=v.video_id WHERE v.user_id="+r.getSession().getAttribute("userId")+" ORDER BY q.position"; return c.createStatement().executeQuery(q); }
  private void progressApi(HttpServletRequest r, HttpServletResponse s) throws Exception {
    s.setContentType("application/json");
    PrintWriter out = s.getWriter();
    out.print("{");
    out.print("\"active\":" + QueueProcessor.active + ",");
    out.print("\"stats\":" + statsJson(r) + ",");
    out.print("\"videos\":[");
    try (Connection c = Db.get()) {
      String q = admin(r) 
        ? "SELECT v.*, u.username, q.position FROM videos v JOIN users u ON v.user_id=u.user_id LEFT JOIN queue q ON q.video_id=v.video_id ORDER BY q.position" 
        : "SELECT v.*, u.username, q.position FROM videos v JOIN users u ON v.user_id=u.user_id LEFT JOIN queue q ON q.video_id=v.video_id WHERE v.user_id=" + r.getSession().getAttribute("userId") + " ORDER BY q.position";
      try (Statement stmt = c.createStatement(); ResultSet rs = stmt.executeQuery(q)) {
        boolean first = true;
        while (rs.next()) {
          if (!first) out.print(",");
          out.print(String.format("{\"id\":%d,\"status\":\"%s\",\"progress\":%d,\"position\":%s,\"stored_name\":\"%s\",\"video_name\":\"%s\",\"category\":\"%s\"}",
            rs.getInt("video_id"),
            rs.getString("status"),
            rs.getInt("progress"),
            rs.getString("position") != null ? "\"" + rs.getString("position") + "\"" : "null",
            rs.getString("stored_name").replace("\"", "\\\""),
            rs.getString("video_name").replace("\"", "\\\""),
            rs.getString("category") != null ? rs.getString("category").replace("\"", "\\\"") : ""
          ));
          first = false;
        }
      }
    }
    out.print("]");
    out.print("}");
  }
  private String statsJson(HttpServletRequest r) throws Exception {
    String where=admin(r)?"":" WHERE user_id="+r.getSession().getAttribute("userId");
    StringBuilder b=new StringBuilder();
    b.append("{");
    try(Connection c=Db.get();Statement s=c.createStatement()){
      boolean first = true;
      for(String x:new String[]{"ALL","WAITING","PROCESSING","COMPLETED","FAILED"}){
        String q="SELECT count(*) FROM videos"+(x.equals("ALL")?where:(where.isEmpty()?" WHERE status='"+x+"'":where+" AND status='"+x+"'"));
        ResultSet z=s.executeQuery(q);
        z.next();
        if(!first) b.append(",");
        b.append("\"").append(x).append("\":").append(z.getInt(1));
        first = false;
      }
    }
    b.append("}");
    return b.toString();
  }
  private void delete(HttpServletRequest r) throws Exception {
    int videoId = Integer.parseInt(r.getParameter("id"));
    int userId = (Integer)r.getSession().getAttribute("userId");
    boolean isAdmin = admin(r);
    
    try (Connection c = Db.get()) {
      String storedName = null;
      boolean allowed = false;
      String query = "SELECT stored_name, user_id FROM videos WHERE video_id = ?";
      try (PreparedStatement p = c.prepareStatement(query)) {
        p.setInt(1, videoId);
        try (ResultSet rs = p.executeQuery()) {
          if (rs.next()) {
            storedName = rs.getString("stored_name");
            int ownerId = rs.getInt("user_id");
            if (isAdmin || ownerId == userId) {
              allowed = true;
            }
          }
        }
      }
      
      if (allowed && storedName != null) {
        try (PreparedStatement p = c.prepareStatement("DELETE FROM videos WHERE video_id = ?")) {
          p.setInt(1, videoId);
          p.executeUpdate();
        }
        Path dir = Paths.get("C:/StreamFlow_uploads");
        Path filePath = dir.resolve(storedName);
        Files.deleteIfExists(filePath);
      }
    }
  }
}
