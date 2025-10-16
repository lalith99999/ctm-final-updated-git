<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="java.util.*, com.ctm.model.Tournament" %>
<%
  String username = (String) session.getAttribute("username");
  String role = (String) session.getAttribute("role");
  if (username == null || role == null || !"viewer".equalsIgnoreCase(role)) {
      response.sendRedirect("index.jsp"); return;
  }
  response.setHeader("Cache-Control","no-cache, no-store, must-revalidate");
  response.setHeader("Pragma","no-cache");
  response.setDateHeader("Expires",0);

  List<Tournament> tournaments = (List<Tournament>) request.getAttribute("tournaments");
  if (tournaments == null) { response.sendRedirect("viewtournament"); return; }  // <-- add this
%>

<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <title>Viewer – Tournaments</title>
<style>
:root {
  --bg-main: linear-gradient(160deg, #0d1b2a, #1e3a8a);
  --card-bg: rgba(15, 23, 42, 0.95);
  --accent: #3b82f6;
  --accent-hover: #60a5fa;
  --text: #f8fafc;
  --muted: #94a3b8;
  --radius: 14px;
  --shadow: 0 4px 22px rgba(0, 0, 0, 0.45);
  --font: "Poppins","Segoe UI",sans-serif;
}

/* === BASE === */
body.page {
  margin: 0;
  background: var(--bg-main);
  color: var(--text);
  font-family: var(--font);
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
}

/* === TOPBAR === */
.topbar {
  width: 100%;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 25px;
  background: rgba(15, 23, 42, 0.85);
  box-shadow: 0 2px 10px rgba(0,0,0,0.3);
  position: fixed;
  top: 0;
  left: 0;
  z-index: 10;
}
.topbar .title {
  font-size: 1.2rem;
  font-weight: 600;
  color: var(--accent-hover);
}
.topbar-buttons {
  display: flex;
  gap: 10px;
}
.topbar .btn {
  background: var(--accent);
  color: white;
  padding: 6px 14px;
  border-radius: var(--radius);
  text-decoration: none;
  font-weight: 600;
  transition: 0.3s;
}
.topbar .btn:hover {
  background: var(--accent-hover);
  box-shadow: 0 0 10px rgba(96,165,250,0.6);
}

/* === CARD CONTAINER === */
.card {
  background: var(--card-bg);
  width: 90%;
  max-width: 700px;
  padding: 30px 35px;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  text-align: center;
  animation: fadeIn 0.5s ease;
  margin-top: 90px;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(-10px); }
  to { opacity: 1; transform: translateY(0); }
}

/* === HEADER === */
h2 {
  color: var(--accent-hover);
  margin-bottom: 22px;
  font-size: 1.5rem;
  text-shadow: 0 0 10px rgba(59,130,246,0.4);
}

/* === TABLE === */
.table {
  width: 100%;
  border-collapse: collapse;
  border-radius: var(--radius);
  overflow: hidden;
  box-shadow: var(--shadow);
  background: rgba(30,41,59,0.85);
}
th, td {
  padding: 12px;
  text-align: center;
  font-size: 0.95rem;
}
th {
  background: rgba(59,130,246,0.25);
  color: var(--accent-hover);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
tr:nth-child(even) td {
  background: rgba(255,255,255,0.03);
}
tr:hover td {
  background: rgba(59,130,246,0.08);
  transition: 0.3s;
}

/* === BUTTONS === */
.btn-table {
  background: var(--accent);
  color: white;
  padding: 8px 14px;
  border: none;
  border-radius: var(--radius);
  cursor: pointer;
  text-decoration: none;
  font-weight: 600;
  transition: 0.3s;
}
.btn-table:hover {
  background: var(--accent-hover);
  box-shadow: 0 0 10px rgba(96,165,250,0.6);
}

/* === EMPTY STATE === */
td[colspan="4"] {
  color: var(--muted);
  font-style: italic;
}

/* === RESPONSIVE === */
@media (max-width: 600px) {
  .card {
    padding: 25px;
  }
  th, td {
    padding: 10px 6px;
    font-size: 0.85rem;
  }
  h2 {
    font-size: 1.3rem;
  }
}
</style>
</head>
<body class="page">

  <!-- Topbar -->
  <div class="topbar">
    <div class="title">🏏 Cricket Tournament Manager</div>
    <div class="topbar-buttons">
      <a href="usermain.jsp" class="btn">Home</a>
      <a href="logout" class="btn">Logout</a>
    </div>
  </div>

  <div class="card">
    <h2>Available Tournaments</h2>
    <table class="table">
      <thead><tr><th>ID</th><th>Name</th><th>Format</th><th></th></tr></thead>
      <tbody>
      <%
        if (tournaments == null || tournaments.isEmpty()) {
      %>
        <tr><td colspan="4">No tournaments.</td></tr>
      <%
        } else {
          for (Tournament t : tournaments) {
      %>
        <tr>
          <td><%= t.getId() %></td>
          <td><%= t.getName() %></td>
          <td><%= t.getFormat() %></td>
          <td><a class="btn-table" href="tournamentdetails?tid=<%= t.getId() %>">Open</a></td>
        </tr>
      <%
          }
        }
      %>
      </tbody>
    </table>
  </div>
</body>
</html>
