<%@ page import="java.util.*" %>
<%@ page import="com.mca.video.dto.UserDto" %>
<%@ page import="com.mca.video.dto.VideoDto" %>
<%
  String username = (String)session.getAttribute("username");
  List<UserDto> users = (List<UserDto>)request.getAttribute("usersList");
  List<VideoDto> videos = (List<VideoDto>)request.getAttribute("videos");
  String statsRaw = (String)request.getAttribute("stats");
  
  // Parse stats
  Map<String, Integer> stats = new HashMap<>();
  if (statsRaw != null) {
    for (String s : statsRaw.split(";")) {
      if (s.contains(":")) {
        String[] parts = s.split(":");
        stats.put(parts[0], Integer.parseInt(parts[1]));
      }
    }
  }
  
  boolean isQueueActive = request.getAttribute("isQueueActive") != null ? (Boolean)request.getAttribute("isQueueActive") : false;
%>
<!doctype html>
<html>
<head>
  <title>StreamFlow - Admin Dashboard</title>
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
        <div class="avatar">A</div>
        <div class="user-info">
          <span class="username"><%= username %></span>
          <span class="role">Administrator</span>
        </div>
      </div>

      <!-- Navigation -->
      <ul class="nav-menu">
        <li class="nav-item active">
          <a href="dashboard">
            <svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><rect x="3" y="3" width="7" height="7"></rect><rect x="14" y="3" width="7" height="7"></rect><rect x="14" y="14" width="7" height="7"></rect><rect x="3" y="14" width="7" height="7"></rect></svg>
            Admin Dashboard
          </a>
        </li>
        <li class="nav-item">
          <a href="../logout">
            <svg width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"></path><polyline points="16 17 21 12 16 7"></polyline><line x1="21" y1="12" x2="9" y2="12"></line></svg>
            Sign Out
          </a>
        </li>
      </ul>

      <!-- Queue Status Badge -->
      <div class="sidebar-widget">
        <h4 class="widget-title">Queue Status</h4>
        <div class="queue-status-indicator">
          <span class="indicator-dot <%= isQueueActive ? "running" : "" %>"></span>
          <span class="indicator-text"><%= isQueueActive ? "RUNNING / ACTIVE" : "PAUSED / IDLE" %></span>
        </div>
      </div>
    </aside>

    <!-- Right Content Area -->
    <main class="content-area">
      <header class="content-header">
        <div class="content-title">
          <h2>Admin Command Center</h2>
          <p>Monitor system users, manage video processes, and view direct server queue statistics.</p>
        </div>
      </header>

      <!-- Statistics Grid -->
      <section class="stats-grid">
        <div class="stat-card total">
          <span class="stat-label">Total Users</span>
          <span class="stat-value" id="stat-users"><%= stats.getOrDefault("USERS", 0) %></span>
        </div>
        <div class="stat-card total">
          <span class="stat-label">Total Videos</span>
          <span class="stat-value" id="stat-total"><%= stats.getOrDefault("ALL", 0) %></span>
        </div>
        <div class="stat-card waiting">
          <span class="stat-label">Waiting</span>
          <span class="stat-value" id="stat-waiting"><%= stats.getOrDefault("WAITING", 0) %></span>
        </div>
        <div class="stat-card processing">
          <span class="stat-label">Processing</span>
          <span class="stat-value" id="stat-processing"><%= stats.getOrDefault("PROCESSING", 0) %></span>
        </div>
        <div class="stat-card completed">
          <span class="stat-label">Completed</span>
          <span class="stat-value" id="stat-completed"><%= stats.getOrDefault("COMPLETED", 0) %></span>
        </div>
        <div class="stat-card failed">
          <span class="stat-label">Failed</span>
          <span class="stat-value" id="stat-failed"><%= stats.getOrDefault("FAILED", 0) %></span>
        </div>
      </section>

      <!-- Command Queue Controls -->
      <section class="control-bar">
        <div class="control-label">
          <h3>Queue Control</h3>
          <p>Start, pause, stop or skip the back-end video processing thread execution.</p>
        </div>
        <div class="control-buttons">
          <form method="post" action="control" style="display:inline-block;">
            <button class="btn btn-ctrl btn-start" name="cmd" value="start">
              <svg width="14" height="14" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"></polygon></svg>
              Start Queue
            </button>
          </form>
          <form method="post" action="control" style="display:inline-block;">
            <button class="btn btn-ctrl btn-pause" name="cmd" value="pause">
              <svg width="14" height="14" fill="currentColor" viewBox="0 0 24 24"><rect x="6" y="4" width="4" height="16"></rect><rect x="14" y="4" width="4" height="16"></rect></svg>
              Pause
            </button>
          </form>
          <form method="post" action="control" style="display:inline-block;">
            <button class="btn btn-ctrl btn-stop" name="cmd" value="stop">
              <svg width="14" height="14" fill="currentColor" viewBox="0 0 24 24"><rect x="4" y="4" width="16" height="16"></rect></svg>
              Stop & Reset
            </button>
          </form>
          <form method="post" action="control" style="display:inline-block;">
            <button class="btn btn-ctrl btn-skip" name="cmd" value="skip">
              <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><polygon points="5 4 15 12 5 20 5 4"></polygon><line x1="19" y1="5" x2="19" y2="19"></line></svg>
              Skip Active
            </button>
          </form>
        </div>
      </section>

      <!-- Users Management Table -->
      <h3 style="margin-bottom:16px; font-weight:700;">User Accounts Management</h3>
      <div class="table-container" style="margin-bottom:40px;">
        <table>
          <thead>
            <tr>
              <th>Username</th>
              <th>Email</th>
              <th>Role</th>
              <th>Videos Uploaded</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody id="users-table-body">
            <% if (users != null) {
                 for (UserDto u : users) { %>
                  <tr id="user-row-<%= u.userId %>">
                    <td style="font-weight:600;"><%= u.username %></td>
                    <td><%= u.email %></td>
                    <td><span class="process-tag"><%= u.role %></span></td>
                    <td style="font-weight:600;"><%= u.videoCount %></td>
                    <td>
                      <span class="badge <%= u.active ? "completed" : "failed" %>">
                        <%= u.active ? "Active" : "Suspended" %>
                      </span>
                    </td>
                    <td>
                      <div class="video-actions">
                        <% if (!"admin".equals(u.username)) { %>
                          <form method="post" action="toggle-user" style="display:inline;">
                            <input type="hidden" name="userId" value="<%= u.userId %>">
                            <button type="submit" class="action-btn <%= u.active ? "delete" : "download" %>" style="min-width:110px;">
                              <%= u.active ? "Suspend" : "Activate" %>
                            </button>
                          </form>
                          <form method="post" action="delete-user" style="display:inline;" onsubmit="return confirm('Are you sure you want to delete user and all their videos?');">
                            <input type="hidden" name="userId" value="<%= u.userId %>">
                            <button type="submit" class="action-btn delete">Delete</button>
                          </form>
                        <% } else { %>
                          <span style="color:var(--muted); font-size:12px;">Immutable</span>
                        <% } %>
                      </div>
                    </td>
                  </tr>
            <%   }
               } %>
          </tbody>
        </table>
      </div>

      <!-- Global Queue Monitor Table -->
      <h3 style="margin-bottom:16px; font-weight:700;">Global Videos Queue</h3>
      <div class="table-container">
        <table>
          <thead>
            <tr>
              <th>Video Name</th>
              <th>Process Type</th>
              <th>Uploaded By</th>
              <th>Position</th>
              <th>Status</th>
              <th>Progress</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody id="queue-table-body">
            <% boolean hasItems = false;
               if (videos != null) {
                 for (VideoDto v : videos) {
                   hasItems = true;
            %>
                  <tr id="row-<%= v.id %>">
                    <td style="font-weight:600;"><%= v.videoName %></td>
                    <td><span class="process-tag"><%= v.category != null ? v.category : "Default" %></span></td>
                    <td><%= v.ownerName %></td>
                    <td id="pos-<%= v.id %>"><%= v.position %></td>
                    <td><span id="badge-<%= v.id %>" class="badge <%= v.status.toLowerCase() %>"><%= v.status %></span></td>
                    <td>
                      <div class="progress-container">
                        <div class="progress-track">
                          <div id="bar-<%= v.id %>" class="progress-bar" style="width: <%= v.progress %>%;"></div>
                        </div>
                        <span id="text-<%= v.id %>" class="progress-text"><%= v.progress %>%</span>
                      </div>
                    </td>
                    <td id="actions-<%= v.id %>" data-status="<%= v.status %>">
                      <div class="video-actions">
                        <% if ("COMPLETED".equals(v.status)) { %>
                          <button class="action-btn" onclick="playVideo('<%= v.storedName %>', '<%= v.videoName.replace("'", "\\'") %>', '<%= (v.category != null ? v.category : "Default").replace("'", "\\'") %>')">
                            <svg width="14" height="14" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"></polygon></svg>
                            Play
                          </button>
                          <a class="action-btn download" href="../uploads/<%= v.storedName %>" download="<%= v.videoName %>">
                            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path><polyline points="7 10 12 15 17 10"></polyline><line x1="12" y1="15" x2="12" y2="3"></line></svg>
                            Download
                          </a>
                        <% } else { %>
                          <span style="color:var(--muted); font-size:12px;">Processing...</span>
                        <% } %>
                        <form method="post" action="delete-video" style="display:inline;" onsubmit="return confirm('Are you sure you want to delete this video?');">
                          <input type="hidden" name="id" value="<%= v.id %>">
                          <button type="submit" class="action-btn delete">Delete</button>
                        </form>
                      </div>
                    </td>
                  </tr>
            <%   }
               }
               if (!hasItems) { %>
                <tr id="empty-row">
                  <td colspan="7" style="text-align:center; color:var(--muted); padding:30px;">
                    No videos found in the system queue.
                  </td>
                </tr>
            <% } %>
          </tbody>
        </table>
      </div>
    </main>
  </div>

  <!-- Playback Modal -->
  <div id="videoModal" class="modal-overlay">
    <div class="modal-content">
      <div class="modal-header">
        <h4 class="modal-title" id="modalVideoTitle">Play Video</h4>
        <button class="modal-close" onclick="closeModal()">&times;</button>
      </div>
      <div class="modal-body" style="position: relative;">
        <video id="modalVideoPlayer" style="width:100%; max-height:450px; outline:none;" controls autoplay></video>
        <div id="modalWatermark" style="display: none; position: absolute; top: 35px; right: 35px; color: rgba(255,255,255,0.7); font-family: monospace; font-size: 14px; background: rgba(0,0,0,0.6); padding: 4px 8px; border-radius: 4px; pointer-events: none; border: 1px solid rgba(255,255,255,0.2); font-weight: bold; letter-spacing: 1px; z-index: 10;">STREAMFLOW © WATERMARK</div>
        <div id="modalCodecInfo" style="display: none; position: absolute; bottom: 35px; left: 35px; color: #38bdf8; font-family: monospace; font-size: 12px; background: rgba(15,23,42,0.9); padding: 6px 10px; border-radius: 6px; pointer-events: none; border: 1px solid rgba(56,189,248,0.4); font-weight: bold; z-index: 10;">ENCODED: H.264 / AAC CODEC</div>
        <div id="modalCompressInfo" style="display: none; position: absolute; bottom: 35px; right: 35px; color: #fbbf24; font-family: monospace; font-size: 12px; background: rgba(15,23,42,0.9); padding: 6px 10px; border-radius: 6px; pointer-events: none; border: 1px solid rgba(245,158,11,0.4); font-weight: bold; z-index: 10;">COMPRESSED (720P / LOW BITRATE SIMULATION)</div>
      </div>
    </div>
  </div>

  <!-- Polling Javascript -->
  <script>
    function playVideo(storedName, videoName, category) {
      const modal = document.getElementById('videoModal');
      const player = document.getElementById('modalVideoPlayer');
      const title = document.getElementById('modalVideoTitle');
      const watermark = document.getElementById('modalWatermark');
      const codecInfo = document.getElementById('modalCodecInfo');
      const compressInfo = document.getElementById('modalCompressInfo');
      
      watermark.style.display = 'none';
      codecInfo.style.display = 'none';
      compressInfo.style.display = 'none';
      player.style.filter = 'none';
      
      title.textContent = videoName + ' [' + category + ']';
      player.src = '../uploads/' + storedName;
      
      player.onloadedmetadata = function() {
        if (category === 'Speed Up') player.playbackRate = 2.0;
        else player.playbackRate = 1.0;
        
        if (category === 'Watermark') watermark.style.display = 'block';
        else if (category === 'Apply Filter' || category === 'Filter') player.style.filter = 'sepia(0.8) contrast(1.1) hue-rotate(45deg)';
        else if (category === 'Compress') {
          compressInfo.style.display = 'block';
          player.style.filter = 'contrast(0.85) brightness(0.95)';
        }
        else if (category === 'Encode') codecInfo.style.display = 'block';
      };
      
      modal.classList.add('active');
    }
    
    function closeModal() {
      const modal = document.getElementById('videoModal');
      const player = document.getElementById('modalVideoPlayer');
      modal.classList.remove('active');
      player.pause();
      player.src = '';
    }
    
    document.getElementById('videoModal').addEventListener('click', function(e) {
      if (e.target === this) closeModal();
    });

    function pollProgress() {
      fetch('progress-api')
        .then(res => res.json())
        .then(data => {
          // Update Sidebar
          const dot = document.querySelector('.indicator-dot');
          const text = document.querySelector('.indicator-text');
          if (dot && text) {
            if (data.active) {
              dot.classList.add('running');
              text.textContent = 'RUNNING / ACTIVE';
            } else {
              dot.classList.remove('running');
              text.textContent = 'PAUSED / IDLE';
            }
          }

          // Update Stats
          if (data.stats) {
            const mappings = {
              'users': 'USERS',
              'total': 'ALL',
              'waiting': 'WAITING',
              'processing': 'PROCESSING',
              'completed': 'COMPLETED',
              'failed': 'FAILED'
            };
            Object.keys(mappings).forEach(cls => {
              const el = document.getElementById('stat-' + cls);
              if (el) el.textContent = data.stats[mappings[cls]];
            });
          }

          // Update Users
          if (data.users && data.users.length > 0) {
            const tbody = document.getElementById('users-table-body');
            if (tbody) {
              let rowsHTML = '';
              data.users.forEach(u => {
                const badgeClass = u.active ? 'completed' : 'failed';
                const statusText = u.active ? 'Active' : 'Suspended';
                const actionClass = u.active ? 'delete' : 'download';
                const actionText = u.active ? 'Suspend' : 'Activate';
                
                rowsHTML += `<tr id="user-row-\${u.id}">
                  <td style="font-weight:600;">\${u.username}</td>
                  <td>\${u.email}</td>
                  <td><span class="process-tag">\${u.role}</span></td>
                  <td style="font-weight:600;">\${u.videoCount}</td>
                  <td><span class="badge \${badgeClass}">\${statusText}</span></td>
                  <td>
                    <div class="video-actions">
                      \${u.username !== 'admin' ? `
                        <form method="post" action="toggle-user" style="display:inline;">
                          <input type="hidden" name="userId" value="\${u.id}">
                          <button type="submit" class="action-btn \${actionClass}" style="min-width:110px;">\${actionText}</button>
                        </form>
                        <form method="post" action="delete-user" style="display:inline;" onsubmit="return confirm('Are you sure you want to delete user and all their videos?');">
                          <input type="hidden" name="userId" value="\${u.id}">
                          <button type="submit" class="action-btn delete">Delete</button>
                        </form>
                      ` : '<span style="color:var(--muted); font-size:12px;">Immutable</span>'}
                    </div>
                  </td>
                </tr>`;
              });
              tbody.innerHTML = rowsHTML;
            }
          }

          // Update Videos
          if (data.videos && data.videos.length > 0) {
            const emptyRow = document.getElementById('empty-row');
            if (emptyRow) emptyRow.remove();

            data.videos.forEach(v => {
              const row = document.getElementById('row-' + v.id);
              if (row) {
                const badge = document.getElementById('badge-' + v.id);
                if (badge) {
                  badge.className = 'badge ' + v.status.toLowerCase();
                  badge.textContent = v.status;
                }
                const bar = document.getElementById('bar-' + v.id);
                if (bar) bar.style.width = v.progress + '%';
                const txt = document.getElementById('text-' + v.id);
                if (txt) txt.textContent = v.progress + '%';
                const pos = document.getElementById('pos-' + v.id);
                if (pos) pos.textContent = v.position !== null ? v.position : '-';

                const acts = document.getElementById('actions-' + v.id);
                if (acts) {
                  const currentStatus = acts.getAttribute('data-status');
                  if (currentStatus !== v.status) {
                    acts.setAttribute('data-status', v.status);
                    let innerHTML = '';
                    if (v.status === 'COMPLETED') {
                      innerHTML = `
                        <div class="video-actions">
                          <button class="action-btn" onclick="playVideo('\${v.stored_name}', '\${v.video_name.replace(/'/g, "\\'")}', '\${v.category.replace(/'/g, "\\'")}')">
                            <svg width="14" height="14" fill="currentColor" viewBox="0 0 24 24"><polygon points="5 3 19 12 5 21 5 3"></polygon></svg>
                            Play
                          </button>
                          <a class="action-btn download" href="../uploads/\${v.stored_name}" download="\${v.video_name}">
                            <svg width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"></path><polyline points="7 10 12 15 17 10"></polyline><line x1="12" y1="15" x2="12" y2="3"></line></svg>
                            Download
                          </a>
                      `;
                    } else {
                      innerHTML = `
                        <div class="video-actions">
                          <span style="color:var(--muted); font-size:12px;">Processing...</span>
                      `;
                    }
                    innerHTML += `
                          <form method="post" action="delete-video" style="display:inline;" onsubmit="return confirm('Are you sure you want to delete this video?');">
                            <input type="hidden" name="id" value="\${v.id}">
                            <button type="submit" class="action-btn delete">Delete</button>
                          </form>
                        </div>
                    `;
                    acts.innerHTML = innerHTML;
                  }
                }
              }
            });
          }
        })
        .catch(err => console.error("Error polling Admin API:", err));
    }

    setInterval(pollProgress, 2000);
  </script>
</body>
</html>
