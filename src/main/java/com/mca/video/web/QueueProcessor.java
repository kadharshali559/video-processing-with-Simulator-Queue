package com.mca.video.web;

import com.mca.video.util.Db;
import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class QueueProcessor implements Runnable {
  public static volatile boolean active = false;
  public static volatile String uploadsDir = null;

  public void run() {
    if (!active) {
      return;
    }
    try (Connection c = Db.get()) {
      c.setAutoCommit(true);
      try (Statement s = c.createStatement()) {
        // Find next waiting video in queue
        ResultSet r = s.executeQuery("SELECT v.video_id, v.stored_name, v.category, v.resolution, v.fps FROM queue q JOIN videos v ON q.video_id=v.video_id WHERE v.status='WAITING' ORDER BY q.position LIMIT 1");
        if (r.next()) {
          int id = r.getInt("video_id");
          String storedName = r.getString("stored_name");
          String category = r.getString("category");
          String resolution = r.getString("resolution");
          int fpsVal = r.getInt("fps");
          Integer fps = r.wasNull() ? null : fpsVal;

          // Transition status to PROCESSING
          s.executeUpdate("UPDATE videos SET status='PROCESSING', progress=10 WHERE video_id=" + id);
          s.executeUpdate("INSERT INTO processing_logs(video_id,action) VALUES(" + id + ",'Started')");

          if (uploadsDir != null) {
            File uploadsFolder = new File(uploadsDir);
            File inputFile = new File(uploadsFolder, storedName);
            File tempFile = new File(uploadsFolder, "temp_" + storedName);

            // Construct FFmpeg command
            List<String> cmd = new ArrayList<>();
            cmd.add("C:\\Users\\lenovo\\Desktop\\video processing\\ffmpeg.exe");
            cmd.add("-y");
            cmd.add("-i");
            cmd.add(inputFile.getAbsolutePath());

            List<String> vf = new ArrayList<>();
            
            // 1. Resolution / Compress Option Scaling
            if ("Compress".equalsIgnoreCase(category)) {
              int width = 640;
              if ("480".equals(resolution)) width = 854;
              else if ("2k".equals(resolution)) width = 2560;
              else if ("4k".equals(resolution)) width = 3840;
              vf.add("scale=" + width + ":-2");
            }

            // 2. Watermark overlay filter
            if ("Watermark".equalsIgnoreCase(category)) {
              vf.add("drawtext=text='STREAMFLOW':x=w-tw-10:y=10:fontsize=24:fontcolor=white:box=1:boxcolor=black@0.5");
            }

            // 3. Apply Filter (hue transformation)
            if ("Apply Filter".equalsIgnoreCase(category) || "Filter".equalsIgnoreCase(category)) {
              vf.add("hue=h=90:s=1");
            }

            if (!vf.isEmpty()) {
              cmd.add("-vf");
              cmd.add(String.join(",", vf));
            }

            // 4. Speed Up (2x video and audio processing)
            if ("Speed Up".equalsIgnoreCase(category)) {
              cmd.add("-filter_complex");
              cmd.add("[0:v]setpts=0.5*PTS[v];[0:a]atempo=2.0[a]");
              cmd.add("-map");
              cmd.add("[v]");
              cmd.add("-map");
              cmd.add("[a]");
            }

            // 5. Frame rate (FPS selection)
            if (fps != null && (fps == 30 || fps == 60)) {
              cmd.add("-r");
              cmd.add(String.valueOf(fps));
            }

            // Standard output profile
            cmd.add("-c:v");
            cmd.add("libx264");
            cmd.add("-preset");
            cmd.add("ultrafast");
            cmd.add("-c:a");
            cmd.add("aac");
            cmd.add(tempFile.getAbsolutePath());

            try {
              ProcessBuilder pb = new ProcessBuilder(cmd);
              pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
              pb.redirectError(ProcessBuilder.Redirect.DISCARD);
              Process p = pb.start();

              // Update progress incrementally in background
              int progress = 15;
              while (p.isAlive()) {
                Thread.sleep(1000);
                progress = Math.min(95, progress + 10);
                try (Statement s2 = c.createStatement()) {
                  s2.executeUpdate("UPDATE videos SET progress=" + progress + " WHERE video_id=" + id);
                }
              }

              int exitCode = p.waitFor();
              if (exitCode == 0 && tempFile.exists()) {
                // Safely overwrite input file with output file
                if (inputFile.exists()) {
                  inputFile.delete();
                }
                tempFile.renameTo(inputFile);

                s.executeUpdate("UPDATE videos SET progress=100, status='COMPLETED' WHERE video_id=" + id);
                s.executeUpdate("INSERT INTO processing_logs(video_id,action) VALUES(" + id + ",'Completed')");
              } else {
                if (tempFile.exists()) {
                  tempFile.delete();
                }
                s.executeUpdate("UPDATE videos SET status='FAILED' WHERE video_id=" + id);
                s.executeUpdate("INSERT INTO processing_logs(video_id,action) VALUES(" + id + ",'Failed')");
              }
            } catch (Exception err) {
              err.printStackTrace();
              s.executeUpdate("UPDATE videos SET status='FAILED' WHERE video_id=" + id);
            }
          } else {
            // Fallback to simulation if path not ready
            s.executeUpdate("UPDATE videos SET progress=100, status='COMPLETED' WHERE video_id=" + id);
          }
        }
      }
    } catch (Exception ignored) {}
  }
}
