package com.mca.video.web;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@WebServlet("/uploads/*")
public class UploadsServlet extends HttpServlet {
  private static final String BASE_DIR = "C:/StreamFlow_uploads";

  protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
    String pathInfo = req.getPathInfo();
    if (pathInfo == null || pathInfo.equals("/")) {
      resp.sendError(HttpServletResponse.SC_NOT_FOUND);
      return;
    }

    String filename = pathInfo.substring(1);
    Path filePath = Paths.get(BASE_DIR).resolve(filename).normalize();

    // Prevent directory traversal attacks
    if (!filePath.startsWith(Paths.get(BASE_DIR))) {
      resp.sendError(HttpServletResponse.SC_FORBIDDEN);
      return;
    }

    File file = filePath.toFile();
    if (!file.exists() || file.isDirectory()) {
      resp.sendError(HttpServletResponse.SC_NOT_FOUND);
      return;
    }

    long length = file.length();
    String mimeType = getServletContext().getMimeType(file.getName());
    if (mimeType == null) {
      mimeType = "application/octet-stream";
    }

    String rangeHeader = req.getHeader("Range");
    if (rangeHeader == null || !rangeHeader.startsWith("bytes=")) {
      // Serve full file
      resp.setContentType(mimeType);
      resp.setHeader("Content-Length", String.valueOf(length));
      resp.setHeader("Accept-Ranges", "bytes");
      try (InputStream in = new FileInputStream(file); OutputStream out = resp.getOutputStream()) {
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
          out.write(buffer, 0, read);
        }
      }
      return;
    }

    // Serve partial content (Range Request)
    String[] ranges = rangeHeader.substring(6).split("-");
    long start = Long.parseLong(ranges[0]);
    long end = length - 1;
    if (ranges.length > 1 && !ranges[1].trim().isEmpty()) {
      end = Long.parseLong(ranges[1]);
    }

    if (start > end || start >= length) {
      resp.setHeader("Content-Range", "bytes */" + length);
      resp.sendError(HttpServletResponse.SC_REQUESTED_RANGE_NOT_SATISFIABLE);
      return;
    }

    long contentLength = end - start + 1;
    resp.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT);
    resp.setContentType(mimeType);
    resp.setHeader("Accept-Ranges", "bytes");
    resp.setHeader("Content-Range", "bytes " + start + "-" + end + "/" + length);
    resp.setHeader("Content-Length", String.valueOf(contentLength));

    try (RandomAccessFile raf = new RandomAccessFile(file, "r"); OutputStream out = resp.getOutputStream()) {
      raf.seek(start);
      byte[] buffer = new byte[8192];
      long bytesToRead = contentLength;
      while (bytesToRead > 0) {
        int read = raf.read(buffer, 0, (int) Math.min(buffer.length, bytesToRead));
        if (read == -1) break;
        out.write(buffer, 0, read);
        bytesToRead -= read;
      }
    }
  }
}
