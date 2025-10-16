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
  List<Tournament> list = (List<Tournament>) request.getAttribute("tournaments");
%>
<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <title>Viewer – Tournaments</title>
<style>
:root {
  --bg-main: linear-gradient(160deg, #0d1b2a, #1e3a8a);
  --card-bg: rgba(15, 23, 42, 0.9);
  --accent: #3b82f6;
  --accent-hover: #60a5fa;
  --text: #f8fafc;
  --muted: #94a3b8;
  --radius: 14px;
  --shadow: 0 4px 25px rgba(0, 0, 0, 0.45);
  --font: "Poppins", "Segoe UI", sans-serif;
}

/* === Base === */
body.page {
  margin: 0;
  background: var(--bg-main);
  color: var(--text);
  font-family: var(--font);
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
}

/* === Main Card Container === */
.card {
  background: var(--card-bg);
  padding: 35px 45px;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  text-align: center;
  width: 90%;
  max-width: 1000px;
  animation: fadeIn 0.6s ease;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(-10px); }
  to { opacity: 1; transform: translateY(0); }
}

/* === Title === */
h2 {
  color: var(--accent-hover);
  font-size: 1.7rem;
  margin-bottom: 25px;
  text-shadow: 0 0 10px rgba(59,130,246,0.4);
}

/* === Grid Layout === */
.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: 22px;
}

/* === Tournament Cards === */
.grid .card {
  background: rgba(30, 41, 59, 0.9);
  border: 1px solid rgba(59,130,246,0.3);
  border-radius: var(--radius);
  padding: 22px 18px;
  color: var(--text);
  text-decoration: none;
  box-shadow: var(--shadow);
  transition: all 0.35s ease;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}
.grid .card:hover {
  border-color: var(--accent-hover);
  transform: translateY(-6px) scale(1.02);
  box-shadow: 0 0 18px rgba(96,165,250,0.6);
}

/* === Texts === */
.title {
  font-size: 1.1rem;
  font-weight: 700;
  margin-bottom: 6px;
  color: var(--accent-hover);
}
.sub {
  font-size: 0.9rem;
  color: var(--muted);
}

/* === Empty State === */
.grid:empty::after {
  content: "No tournaments available.";
  color: var(--muted);
  font-style: italic;
  text-align: center;
}

/* === Responsive === */
@media (max-width: 600px) {
  .card {
    padding: 25px 30px;
  }
  h2 {
    font-size: 1.4rem;
  }
}
</style>
</head>
<body class="page">
  <div class="card">
    <h2>Available Tournaments</h2>
    <div class="grid">
      <%
        if (list != null) {
          for (Tournament t : list) {
      %>
        <a class="card" href="tournamentdetails?tid=<%= t.getId() %>">
          <div class="title"><%= t.getName() %></div>
          <div class="sub">Format: <%= t.getFormat() %></div>
        </a>
      <%
          }
        }
      %>
    </div>
  </div>
</body>
</html>
