package com.mca.video.util;

import java.sql.*;

public final class Db {
  private Db() {
  }

  static {
    try {
      Class.forName("com.mysql.cj.jdbc.Driver");
    } catch (ClassNotFoundException e) {
      throw new RuntimeException("MySQL JDBC driver not found", e);
    }
  }

  public static Connection get() throws SQLException {
    String url = "jdbc:mysql://localhost:3306/video_queue?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    return DriverManager.getConnection(url, "root", "123456");
  }
}
