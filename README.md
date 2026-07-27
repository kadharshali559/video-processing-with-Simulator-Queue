# Video Processing Queue Management System

A robust, Java-based web application designed for managing and executing a FIFO (First-In-First-Out) video processing queue. This project is ideal for multi-user platforms where videos are uploaded and processed sequentially (transcoding, compression, filtering, watermarking, and speed adjustments) using FFmpeg.

---

## 🛠️ Languages & Technologies Used

Below are the primary languages and tools utilized in this project, their versions, and the rationale behind their selection:

| Technology / Language | Version | Why It Was Used |
| :--- | :--- | :--- |
| **Java (JDK)** | `17` (LTS) | Used for core back-end server logic, multi-threaded queue execution, external process invocation (FFmpeg), and secure database transactions. JDK 17 provides modern language constructs, optimized garbage collection, and long-term support stability. |
| **Servlet API** | `3.1.0` (`javax.servlet`) | Provides lightweight HTTP request/response handling. Servlets manage authentication filters, file uploads, and session handling without the heavy overhead of large frameworks (like Spring Boot), making deployment on lightweight containers fast. |
| **JSP (JavaServer Pages)**| `2.3` | Facilitates dynamic HTML rendering on the server side. Used to dynamically build user dashboards, video cards, processing queues, and administrator control panels. |
| **SQL (MySQL)** | `8.x` | Structured Query Language is used to model and query the database schema (`video_queue`). Relational constraints (foreign keys, unique indexes) maintain data integrity across users, videos, queue items, and system logs. |
| **FFmpeg** | `4.x` / `5.x` / `6.x` | An industry-standard command-line tool used for transcoding, scaling, watermarking, and altering video/audio streams on the host operating system. |
| **HTML5 & CSS3** | Standard | Powers the structure and presentation. The frontend uses modern custom styling, glassmorphic UI components, sidebars, responsive grids, and animated progress bars for real-time visual feedback. |
| **JavaScript (ES6)** | Standard | Handles minor frontend interactions, confirmation alerts, and dynamic page state updates. |

---

## 🖥️ System Requirements

### Hardware Requirements
*   **Processor (CPU):** Dual-core 2.0 GHz or higher (Intel Core i3/i5/i7 or AMD Ryzen equivalents recommended). Video transcoding is a CPU-intensive operation.
*   **Memory (RAM):** Minimum 4 GB (8 GB or higher highly recommended to run the Java runtime, Tomcat server, and MySQL database concurrently).
*   **Storage (Hard Drive):** 2 GB of free disk space for project binaries and logs, plus additional space corresponding to the volume and size of uploaded video files.

### Software Requirements
*   **Operating System:** Windows 10/11, macOS, or modern Linux distributions.
*   **Java Runtime & Development Kit:** JDK 17 installed and added to your system path.
*   **Web Server:** Apache Tomcat 9.0 (native compatibility with the `javax.servlet` namespace).
*   **Database:** MySQL Server 8.0 or higher.
*   **Build Tool:** Apache Maven 3.6+ (or use the packaged Maven wrapper).
*   **Video Library:** FFmpeg executable downloaded and configured on your path (or absolute path set in the project).

---

## 🚀 Key Functionality

1.  **Role-Based Access Control (RBAC):**
    *   **USER:** Register, login, upload video files, specify custom processing actions, track their video progress in the queue, and stream or download finished videos.
    *   **ADMIN:** Full access to system logs, view and alter the active processing queue, manage registered user states, and monitor processing logs.
2.  **Custom Video Manipulation Actions:**
    *   **Compress (Resolution):** Scales down or changes resolution to 480p, 2k, or 4k using FFmpeg scaling libraries.
    *   **Watermark:** Overlays a high-contrast watermark text (`STREAMFLOW`) on the top-right corner of the video.
    *   **Color Filter:** Applies a custom hue filter (`hue=h=90:s=1`) to transform video color grading.
    *   **Speed Up (2x):** Accelerates video frames by 2x while dynamically processing and pitch-correcting the audio stream (`atempo`).
    *   **Frame Rate (FPS):** Alters video rendering speed to a constant 30 FPS or 60 FPS.
3.  **FIFO Queue Engine:**
    *   Background thread pool handles tasks strictly in the order they are inserted (First-In-First-Out).
    *   Tracks state transitions automatically: `WAITING` ➔ `PROCESSING` ➔ `COMPLETED` or `FAILED`.
    *   Increments progress bars on the frontend in real-time as FFmpeg processes run.
4.  **Logging & Auditing:**
    *   Saves actions such as 'Started', 'Completed', or 'Failed' in the database along with timestamps for system administration auditing.

---

## 💻 Step-by-Step Installation & Setup

### Step 1: Clone and Open
Download this repository folder and open it in your preferred IDE (e.g. IntelliJ IDEA, Eclipse, or VS Code).

### Step 2: Database Setup
1.  Open your command line and log in to MySQL:
    ```bash
    mysql -u root -p
    ```
2.  Import the database schema and seeded data using the schema file:
    ```sql
    mysql -u root -p < database/schema.sql
    ```
    *Alternatively, copy the SQL commands in `database/schema.sql` and run them directly in MySQL Workbench or phpMyAdmin.*

### Step 3: Database & FFmpeg Configuration
1.  **MySQL Settings:** Open [Db.java](file:///c:/Users/lenovo/Desktop/video%20processing/attemp%204vp/src/main/java/com/mca/video/util/Db.java) and change the database credentials to match your MySQL server password (default is set to user `root` with password `123456`):
    ```java
    public static Connection get() throws SQLException {
      String url = "jdbc:mysql://localhost:3306/video_queue?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
      return DriverManager.getConnection(url, "YOUR_USER", "YOUR_PASSWORD");
    }
    ```
2.  **FFmpeg Configuration:** Open [QueueProcessor.java](file:///c:/Users/lenovo/Desktop/video%20processing/attemp%204vp/src/main/java/com/mca/video/web/QueueProcessor.java) and update the absolute path to your `ffmpeg.exe` file (line 42):
    ```java
    cmd.add("C:\\path\\to\\your\\ffmpeg.exe");
    ```

### Step 4: Build the Project
In the root directory of the project (containing `pom.xml`), build the `.war` deployment file using Maven:
```bash
mvn clean package
```
This generates a compiled `VideoProcessingQueue.war` inside the `target/` directory.

### Step 5: Deploy to Tomcat
1.  Copy the compiled `VideoProcessingQueue.war` file from the `target/` folder.
2.  Paste the file into the `webapps` directory of your Apache Tomcat server installation (e.g. `C:\Program Files\Apache Software Foundation\Tomcat 9.0\webapps\`).
3.  Start the Tomcat server (using Tomcat Services or running `startup.bat` / `startup.sh` in the Tomcat `bin` folder).
4.  Open your browser and navigate to:
    ```url
    http://localhost:8080/VideoProcessingQueue/
    ```

### Step 6: Logging In
*   **Seed Administrator Credentials:**
    *   **Username:** `admin`
    *   **Password:** `Admin@123`
*   **User Credentials:** Register any new user directly using the sign-up page on the login interface.

---

## 🔍 How to Monitor/Check the Database

You can query the database status using either the command line or visual database management software:

### 1. Checking the Database via Command Prompt (CMD)

Open your command prompt and run the following queries:

*   **Login to MySQL:**
    ```bash
    mysql -u root -p
    ```
*   **Select Database:**
    ```sql
    USE video_queue;
    ```
*   **Check Registered Users:**
    ```sql
    SELECT user_id, username, email, role, active FROM users;
    ```
*   **Check Uploaded Videos & Processing Statuses:**
    ```sql
    SELECT video_id, original_name, stored_name, status, progress, upload_date FROM videos;
    ```
*   **Check Current Queue Order (FIFO):**
    ```sql
    SELECT q.queue_id, q.position, v.original_name, v.status 
    FROM queue q 
    JOIN videos v ON q.video_id = v.video_id 
    ORDER BY q.position ASC;
    ```
*   **Check Processing History Logs:**
    ```sql
    SELECT l.log_id, v.original_name, l.action, l.details, l.logged_at 
    FROM processing_logs l 
    LEFT JOIN videos v ON l.video_id = v.video_id 
    ORDER BY l.logged_at DESC;
    ```

### 2. Checking the Database via Graphic UI Tools (Workbench/DBeaver)
1.  Launch your tool (e.g. **MySQL Workbench** or **DBeaver**).
2.  Create a connection with parameters:
    *   **Connection Name:** `VideoQueueConn`
    *   **Host:** `localhost`
    *   **Port:** `3306`
    *   **Database Schema:** `video_queue`
    *   **Username:** `root`
    *   **Password:** `[your_password]`
3.  Connect, expand the `video_queue` database, and double-click the tables (`users`, `videos`, `queue`, `processing_logs`) to view data rows in grid view or execute custom query scripts.
