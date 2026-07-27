package com.mca.video.web;

import com.mca.video.util.Db;
import org.mindrot.jbcrypt.BCrypt;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.*;

@WebServlet({"/login", "/register", "/logout"})
public class AuthServlet extends HttpServlet {
  protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
    if ("/logout".equals(req.getServletPath())) { req.getSession().invalidate(); resp.sendRedirect(req.getContextPath()+"/login"); return; }
    req.getRequestDispatcher(req.getServletPath()+".jsp").forward(req, resp);
  }
  protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    if ("/register".equals(req.getServletPath())) register(req, resp); else login(req, resp);
  }
  private void register(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    String username=req.getParameter("username").trim(), email=req.getParameter("email").trim(), password=req.getParameter("password");
    if(username.length()<3 || password.length()<6) { redirect(resp,"register","Username must be 3+ characters and password 6+ characters."); return; }
    try(Connection c=Db.get(); PreparedStatement p=c.prepareStatement("INSERT INTO users(username,email,password) VALUES(?,?,?)")) {
      p.setString(1,username); p.setString(2,email); p.setString(3,BCrypt.hashpw(password, BCrypt.gensalt())); p.executeUpdate();
      resp.sendRedirect("login?msg="+encode("Account created. Please sign in."));
    } catch(SQLIntegrityConstraintViolationException e) { redirect(resp,"register","That username or email is already registered."); }
      catch(SQLException e) { redirect(resp,"register","Database unavailable. Start MySQL on port 3306 and import schema.sql."); }
  }
  private void login(HttpServletRequest req, HttpServletResponse resp) throws IOException {
    try(Connection c=Db.get(); PreparedStatement p=c.prepareStatement("SELECT * FROM users WHERE username=? AND active=1")) {
      p.setString(1,req.getParameter("username").trim()); ResultSet user=p.executeQuery();
      if(user.next() && BCrypt.checkpw(req.getParameter("password"),user.getString("password"))) {
        HttpSession session=req.getSession();
        session.setAttribute("userId",user.getInt("user_id"));
        session.setAttribute("role",user.getString("role"));
        session.setAttribute("username",user.getString("username"));
        if ("ADMIN".equals(user.getString("role"))) {
          resp.sendRedirect("admin/dashboard");
        } else {
          resp.sendRedirect("app/dashboard");
        }
        return;
      }
      redirect(resp,"login","Invalid username or password.");
    } catch(SQLException e) { e.printStackTrace(); redirect(resp,"login","Database error: " + e.getMessage()); }
  }
  private void redirect(HttpServletResponse resp,String page,String message) throws IOException { resp.sendRedirect(page+"?error="+encode(message)); }
  private String encode(String text) { return URLEncoder.encode(text, StandardCharsets.UTF_8); }
}