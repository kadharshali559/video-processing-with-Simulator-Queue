<%@ page import="java.util.*" %>
<%
  boolean admin = "ADMIN".equals(session.getAttribute("role"));
  String username = (String)session.getAttribute("username");
  List<String> processTypes = (List<String>)request.getAttribute("processTypes");
  boolean isQueueActive = request.getAttribute("isQueueActive") != null ? (Boolean)request.getAttribute("isQueueActive") : false;
%>
<!doctype html>
<html>
<head>
  <title>StreamFlow - Upload Video</title>
  <link rel="stylesheet" href="../css/app.css">
  <link href="https://fonts.googleapis.com/css2?family=Outfit:wght@400;600;700;800&family=Inter:wght@400;600;700&display=swap" rel="stylesheet">
</head>
<body>
  <div class="app-layout">
    <!-- Left Sidebar -->
    <aside class="sidebar">
      <div class="sidebar-logo">
        <svg xmlns="http://www.w3.org/2000/svg" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" viewBox="0 0 24 24">
          <defs>
            <linearGradient id="logo-grad" x1="0%" y1="0%" x2="100%" y2="100%">
              <stop offset="0%" stop-color="#a5f3fc" />
              <stop offset="50%" stop-color="#00bcd4" />
              <stop offset="100%" stop-color="#0077b6" />
            </linearGradient>
          </defs>
          <path d="M23 7a2 2 0 0 0-2.45-1.45L16 7V5a2 2 0 0 0-2-2H2a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-2l4.55 1.45A2 2 0 0 0 23 17V7z" />
        </svg>
        <span>StreamFlow</span>
      </div>

      <!-- User Badge -->
      <div class="user-badge">
        <div class="avatar"><%= username != null && !username.isEmpty() ? username.substring(0, 1).toUpperCase() : "U" %></div>
        <div class="user-info">
          <span class="username"><%= username %></span>
          <span class="role"><%= admin ? "Administrator" : "User" %></span>
        </div>
      </div>

      <!-- Navigation -->
      <ul class="nav-menu">
        <li class="nav-item">
          <a href="dashboard">
            <svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><rect x="3" y="3" width="7" height="7"></rect><rect x="14" y="3" width="7" height="7"></rect><rect x="14" y="14" width="7" height="7"></rect><rect x="3" y="14" width="7" height="7"></rect></svg>
            Dashboard
          </a>
        </li>
        <li class="nav-item active">
          <a href="upload">
            <svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path><polyline points="17 8 12 3 7 8"></polyline><line x1="12" y1="3" x2="12" y2="15"></line></svg>
            Upload Video
          </a>
        </li>
        <li class="nav-item">
          <a href="videos">
            <svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><polygon points="23 7 16 12 23 17 23 7"></polygon><rect x="1" y="5" width="15" height="14" rx="2" ry="2"></rect></svg>
            Videos
          </a>
        </li>
        <li class="nav-item">
          <a href="../logout">
            <svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path><polyline points="16 17 21 12 16 7"></polyline><line x1="21" y1="12" x2="9" y2="12"></line></svg>
            Sign Out
          </a>
        </li>
      </ul>

      <!-- Queue Status Sidebar Badge -->
      <div class="sidebar-widget">
        <h4 class="widget-title">Queue Status</h4>
        <div class="queue-status-indicator">
          <span class="indicator-dot <%= isQueueActive ? "running" : "" %>"></span>
          <span class="indicator-text"><%= isQueueActive ? "RUNNING / ACTIVE" : "PAUSED / IDLE" %></span>
        </div>
      </div>

      <!-- Add Process Type Widget -->
      <div class="sidebar-widget">
        <h4 class="widget-title">Process Types</h4>
        <div class="process-list">
          <% if (processTypes != null) {
               for (String pt : processTypes) { %>
                <span class="process-tag"><%= pt %></span>
          <%   }
             } %>
        </div>
        <form method="post" action="add-process-type" class="mini-form">
          <input name="name" placeholder="New type..." required>
          <button>+</button>
        </form>
      </div>
    </aside>

    <!-- Right Content Area -->
    <main class="content-area">
      <header class="content-header">
        <div class="content-title">
          <h2>Upload Video</h2>
          <p>Add a new video file to the queue and select its processing parameters.</p>
        </div>
      </header>

      <div class="upload-card-wrapper">
        <div class="card">
          <h3 style="margin-bottom: 20px; font-size: 20px; font-weight: 700;">Video Settings</h3>
          <form method="post" action="upload" enctype="multipart/form-data">
            <div class="field">
              <label for="name">Video Title</label>
              <input type="text" id="name" name="name" placeholder="Enter a descriptive title" required>
            </div>
            
            <div class="field">
              <label for="category">Process Type</label>
              <select id="category" name="category" onchange="toggleCompressOptions(this.value)" required>
                <% if (processTypes != null) {
                     for (String pt : processTypes) { %>
                      <option value="<%= pt %>"><%= pt %></option>
                <%   }
                   } %>
              </select>
            </div>

            <!-- Compress Options (Hidden by default) -->
            <div id="compress-options" style="display: none; border-top: 1px solid var(--line); margin-top: 20px; padding-top: 20px;">
              <div class="field">
                <label for="resolution">Target Resolution</label>
                <select id="resolution" name="resolution">
                  <option value="640">640 (640x360)</option>
                  <option value="480">480 (854x480)</option>
                  <option value="2k">2k (2560x1440)</option>
                  <option value="4k">4k (3840x2160)</option>
                </select>
              </div>
              <div class="field">
                <label for="fps">Target FPS</label>
                <select id="fps" name="fps">
                  <option value="30">30 FPS</option>
                  <option value="60">60 FPS</option>
                </select>
              </div>
            </div>
            
            <div class="field">
              <label for="file">Video File</label>
              <input type="file" id="file" name="file" accept="video/mp4,video/webm,video/ogg,video/quicktime,video/x-msvideo" required>
              <p style="font-size:11px; color:var(--muted); margin-top:6px;">Supported formats: MP4, WebM, OGG, MOV, AVI (Max 500MB)</p>
            </div>
            
            <button type="submit" style="margin-top: 10px;">Upload & Add to Queue</button>
          </form>
        </div>
      </div>
    </main>
  </div>

  <script>
    function toggleCompressOptions(val) {
      const opts = document.getElementById('compress-options');
      if (val === 'Compress') {
        opts.style.display = 'block';
      } else {
        opts.style.display = 'none';
      }
    }
    // Set initial state
    document.addEventListener("DOMContentLoaded", function() {
      toggleCompressOptions(document.getElementById('category').value);
    });
  </script>
</body>
</html>
