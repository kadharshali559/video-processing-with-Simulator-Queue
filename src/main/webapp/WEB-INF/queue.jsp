<%@ page import="java.util.List" %>
<%@ page import="com.mca.video.dto.VideoDto" %>
<% List<VideoDto> videos = (List<VideoDto>)request.getAttribute("videos"); %>
<!doctype html>
<html>
<head>
  <title>Queue Controls</title>
  <link rel="stylesheet" href="../css/app.css">
</head>
<body>
  <nav><a href="dashboard">Dashboard</a> | <a href="videos">Videos</a> | <a href="../logout">Logout</a></nav>
  <main>
    <h1>Queue management</h1>
    <form method="post" action="control">
      <button name="cmd" value="start">Start / automatic</button>
      <button name="cmd" value="pause">Pause</button>
      <button name="cmd" value="resume">Resume</button>
      <button name="cmd" value="stop">Stop</button>
      <button name="cmd" value="skip">Skip current</button>
    </form>
    <p>Processing begins automatically every 5 seconds when a waiting item exists.</p>
    <table>
      <tr>
        <th>Title</th>
        <th>Owner</th>
        <th>Position</th>
        <th>Status</th>
        <th>Progress</th>
      </tr>
      <% if (videos != null) {
           for (VideoDto v : videos) { %>
            <tr>
              <td><%=v.videoName%></td>
              <td><%=v.ownerName%></td>
              <td><%=v.position%></td>
              <td><%=v.status%></td>
              <td><%=v.progress%>%</td>
            </tr>
      <%   }
         } %>
    </table>
  </main>
</body>
</html>
