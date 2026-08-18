# 🎥 Simple Video Processing Queue System

This is a Java web application that helps you upload, queue, and process videos one by one (First-In, First-Out). If many users upload videos at the same time, the system processes them in order. It uses a tool called **FFmpeg** to change resolutions, add watermarks, apply color filters, speed up videos, and change frame rates.

---

## 🛠️ Technologies Used

Here are the tools used to build this project and why we chose them:

| Tool | Version | What it does in simple terms |
| :--- | :--- | :--- |
| **Java** | `17` | The main programming language used to run the server, queue files, and talk to database. |
| **Spring Boot** | `3.3.2` | A framework that makes it easy to build Java web applications. |
| **JSP & JSTL** | Standard | Used to design the web pages (dashboards, login screens, progress bars). |
| **PostgreSQL** | `14` or newer | The database that stores information about users, videos, queues, and history logs. |
| **FFmpeg** | `4.x` to `6.x` | A tool installed on the computer to do the actual video editing (scaling, watermarking, speed changes). |
| **HTML, CSS, JS** | Standard | Creates the website look, layouts, and handles simple buttons or pop-up alerts. |

---

## 🖥️ System Requirements

### 🔌 Hardware Needs
*   **Processor (CPU):** A standard dual-core processor. Editing videos uses a lot of CPU power.
*   **RAM (Memory):** At least 4 GB (8 GB is better) to run the database, Java server, and video tool at the same time.
*   **Storage (Hard Disk):** 2 GB for the project files, plus extra space depending on how many videos you upload.

### 💿 Software Needs
*   **Operating System:** Windows 10/11, macOS, or Linux.
*   **Java:** JDK 17 installed on your computer.
*   **Web Server:** Apache Tomcat 10 or newer (needed if running externally).
*   **Database:** PostgreSQL database.
*   **Build Tool:** Maven (comes with the project).
*   **Video Tool:** FFmpeg installed on your computer.

---

## 🚀 Key Features

1.  **Two User Roles:**
    *   **Regular User:** Can sign up, log in, upload videos, choose editing options (like adding a watermark), check video status, and download/watch the finished video.
    *   **Admin:** Can check logs, manage other users, control the video queue, and see what the server is doing.
2.  **Video Editing Actions:**
    *   **Compress:** Shrink the video size or change it to 480p, 2k, or 4k resolution.
    *   **Watermark:** Put the text `STREAMFLOW` on the top-right corner of the video.
    *   **Color Filter:** Change the colors of the video to a different tone.
    *   **Speed Up:** Make the video play 2x faster (while keeping the sound pitch normal).
    *   **Frame Rate:** Change the video speed to 30 or 60 frames per second (FPS).
3.  **Automatic Queue:**
    *   Videos are processed strictly in the order they are uploaded.
    *   Statuses change automatically: `WAITING` ➔ `PROCESSING` ➔ `COMPLETED` or `FAILED`.
    *   Users can see a real-time progress bar on the website.
4.  **Activity Logs:**
    *   The database records when a video starts, finishes, or fails.

---

## 💻 Step-by-Step Installation & Setup

### Step 1: Download and Open
Download this project folder and open it in your IDE (like VS Code, Eclipse, or IntelliJ IDEA).

### Step 2: Set up the Database
1. Open your PostgreSQL tool (like pgAdmin, DBeaver, or command prompt) and log in:
   ```bash
   psql -U postgres
   ```
2. Create a new database named `video_queue`:
   ```sql
   CREATE DATABASE video_queue;
   ```
3. Run the SQL commands in `database/schema.sql` to create the tables. You can copy-paste them, or run this command:
   ```bash
   psql -U postgres -d video_queue -f database/schema.sql
   ```

   > [!NOTE]
   > Spring Boot will automatically create the tables if they don't exist. It will also create a default admin account automatically.

### Step 3: Configure Settings
1. Open the [application.properties](file:///c:/Users/lenovo/Desktop/video%20processing/attemp%204vp/src/main/resources/application.properties) file.
2. Update the database password (and username if different) to match your local setup:
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/video_queue
   spring.datasource.username=postgres
   spring.datasource.password=HARSHALI
   ```
3. Put the path to your local `ffmpeg.exe` file:
   ```properties
   streamflow.ffmpeg-path=C:\\Users\\lenovo\\Desktop\\video processing\\ffmpeg.exe
   ```

   > [!TIP]
   > For Windows paths, use double backslashes `\\` so the application can read the path correctly.

### Step 4: Build the Project
Open your terminal in the project folder and run:
```bash
mvn clean package
```
This will compile the project and create a file named `VideoProcessingQueue.war` inside the `target` folder.

### Step 5: Run the Project

#### **Option A: Run using Maven (Easiest for testing)**
In your terminal, run:
```bash
mvn spring-boot:run
```
Then, open your web browser and go to `http://localhost:8080/`.

#### **Option B: Run on Apache Tomcat Server**
1. Copy the `VideoProcessingQueue.war` file from the `target` folder.
2. Paste it into your Tomcat installation's `webapps` folder (e.g. `C:\Program Files\Apache Software Foundation\Tomcat 10.1\webapps\`).
   
   > [!IMPORTANT]
   > This project uses modern Java settings and **requires Tomcat version 10 or higher**. It will not run on older Tomcat 9 servers.
   
3. Start your Tomcat server.
4. Go to `http://localhost:8080/VideoProcessingQueue/` in your browser.

### Step 6: Log In
*   **Admin Username:** `admin`
*   **Admin Password:** `Admin@123`
*   **Users:** Go to the register page on the website to create a new user account.

---

## 🔍 How to Check database records

### 1. Using Command Prompt (CMD)

Open command prompt and run these commands to check what is in your database:

*   **Log in to PostgreSQL:**
    ```bash
    psql -U postgres
    ```
*   **Connect to database:**
    ```sql
    \c video_queue
    ```
*   **Show all users:**
    ```sql
    SELECT user_id, username, email, role, active FROM users;
    ```
*   **Show all uploaded videos and status:**
    ```sql
    SELECT video_id, original_name, stored_name, status, progress, upload_date FROM videos;
    ```
*   **Show current order of queue:**
    ```sql
    SELECT q.queue_id, q.position, v.original_name, v.status 
    FROM queue q 
    JOIN videos v ON q.video_id = v.video_id 
    ORDER BY q.position ASC;
    ```
*   **Show history logs (newest first):**
    ```sql
    SELECT l.log_id, v.original_name, l.action, l.details, l.logged_at 
    FROM processing_logs l 
    LEFT JOIN videos v ON l.video_id = v.video_id 
    ORDER BY l.logged_at DESC;
    ```

### 2. Using Graphic UI Tools (pgAdmin/DBeaver)
1. Open **pgAdmin** or **DBeaver**.
2. Connect using these details:
   *   **Host:** `localhost`
   *   **Port:** `5432`
   *   **Database:** `video_queue`
   *   **Username:** `postgres`
   *   **Password:** `HARSHALI` (or your local password)
3. Open database tables to view lists of `users`, `videos`, `queue`, and `processing_logs`.

---

## 🔮 Future Improvements

Here are things we want to add to this project in the future:

*   **✉️ Message Brokers (RabbitMQ / Kafka):** To handle high traffic and run video editing services on separate servers.
*   **☁️ Cloud Storage (AWS S3):** Save videos directly in the cloud instead of using local computer storage.
*   **🔌 Real-Time Page Updates (WebSockets):** Update progress bars instantly on the screen without refreshing the page.
*   **🐳 Container Support (Docker):** Wrap the app in Docker to run it easily on any computer or server.
*   **🛡️ Easy Login:** Add option to log in using Google or GitHub.
*   **📊 Graphs and Statistics:** Add dashboard charts to show average waiting times and processing reports.
