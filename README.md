# Video Processing Queue Management System

MCA project using Java Servlet/JSP, MySQL and Tomcat 10+. It has `ADMIN` and `USER` roles, FIFO simulated processing, access control, upload metadata, and streaming/download links for completed files.

## Run

1. Create the database with `mysql -u root -p < database/schema.sql`.
2. Update MySQL credentials in `src/main/java/com/mca/video/util/Db.java` (or environment variables `DB_USER`, `DB_PASSWORD`, `DB_URL`).
3. Run `mvn package`, copy `target/VideoProcessingQueue.war` to Tomcat's `webapps`, and open `http://localhost:8080/VideoProcessingQueue/`.
4. Sign in as `admin` / `Admin@123`, or register a user. Change the seeded admin password after the demonstration.

Uploaded files are stored in `uploads/` beneath the deployed application. The processor is a safe simulation; connect FFmpeg later if actual conversion is required.
