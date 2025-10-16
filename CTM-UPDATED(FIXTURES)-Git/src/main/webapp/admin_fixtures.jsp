<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="java.util.*, com.ctm.model.Tournament, com.ctm.model.Stadium" %>
<%
  String role = (String) session.getAttribute("role");
  if (role == null || !"admin".equalsIgnoreCase(role)) {
      response.sendRedirect("index.jsp");
      return;
  }

  String msg = (String) request.getAttribute("msg");
  String err = (String) request.getAttribute("err");
  List<Map<String, Object>> tournaments = (List<Map<String, Object>>) request.getAttribute("tournamentStats");
%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>Generate Fixtures</title>
<style>
/* === GLOBAL THEME === */
:root {
  --bg: linear-gradient(160deg,#0d1b2a,#1e3a8a);
  --card-bg: rgba(25,33,60,0.95);
  --accent: #3b82f6;
  --accent-hover: #60a5fa;
  --success: #22c55e;
  --danger: #ef4444;
  --text: #f8fafc;
  --muted: #a1a1aa;
  --radius: 18px;
  --shadow: 0 4px 25px rgba(0,0,0,0.45);
  --font: "Poppins","Segoe UI",sans-serif;
}

/* === BASE PAGE === */
body {
  margin: 0;
  background: var(--bg);
  color: var(--text);
  font-family: var(--font);
  min-height: 100vh;
}

/* === HEADER BAR === */
.top {
  background: rgba(15,23,42,0.95);
  padding: 18px 30px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 2px solid var(--accent);
  box-shadow: var(--shadow);
}
.brand { font-size:1.5rem; font-weight:700; color:var(--accent); }
.link { color:var(--accent-hover); text-decoration:none; font-weight:600; margin-left:20px; }
.link:hover { text-decoration:underline; }

/* === CONTAINER === */
.wrap {
  margin: 40px auto;
  width: 70%;
  text-align: center;
}

/* === NOTICE === */
.note {
  background: rgba(30,58,138,0.3);
  border-left:5px solid var(--accent);
  border-radius: var(--radius);
  padding:12px 15px;
  font-size:0.95rem;
  margin-bottom:25px;
}

/* === MESSAGES === */
.banner {
  padding:12px;
  border-radius:var(--radius);
  font-weight:600;
  text-align:center;
  margin-bottom:20px;
}
.banner.success { background:rgba(34,197,94,0.2); border-left:5px solid var(--success); }
.banner.error { background:rgba(239,68,68,0.2); border-left:5px solid var(--danger); }

/* === TOURNAMENT SCROLLER === */
.scroll-row {
  display:flex;
  overflow-x:auto;
  gap:25px;
  padding-bottom:10px;
  scroll-behavior:smooth;
}
.scroll-row::-webkit-scrollbar {
  height:8px;
}
.scroll-row::-webkit-scrollbar-thumb {
  background:var(--accent);
  border-radius:10px;
}

/* === TOURNAMENT CARD === */
.tour-card {
  flex:0 0 60%;
  background:var(--card-bg);
  border-radius:var(--radius);
  box-shadow:var(--shadow);
  padding:25px;
  text-align:center;
  transition:transform 0.3s;
}
.tour-card:hover { transform:translateY(-4px); }
.tour-title {
  font-size:1.2rem;
  font-weight:700;
  color:var(--accent-hover);
  margin-bottom:10px;
}

/* === TEAMS INSIDE CARD === */
.team-list {
  display:flex;
  flex-wrap:wrap;
  justify-content:center;
  gap:8px;
  margin-bottom:15px;
}
.team {
  padding:6px 12px;
  border-radius:10px;
  background:rgba(51,65,85,0.7);
  color:var(--text);
  font-weight:600;
  font-size:0.9rem;
}
.team.low {
  background:rgba(239,68,68,0.4);
  color:#fee2e2;
}

/* === FORM === */
form { margin-top:8px; }
select, button {
  padding:8px 12px;
  border-radius:var(--radius);
  font-weight:600;
  border:none;
  outline:none;
}
select {
  background:rgba(15,23,42,0.8);
  color:var(--text);
  border:1px solid #334155;
}
button {
  background:var(--accent);
  color:white;
  margin-left:10px;
  cursor:pointer;
  transition:0.3s;
}
button:hover {
  background:var(--accent-hover);
  box-shadow:0 0 10px rgba(96,165,250,0.4);
}
button[disabled] {
  background:#475569;
  cursor:not-allowed;
  opacity:0.7;
}

/* === EMPTY === */
.empty {
  color:var(--muted);
  font-style:italic;
  margin-top:20px;
}
</style>
</head>

<body>
<div class="top">
  <div class="brand">🏏 Generate Fixtures</div>
  <div><a href="adminmain.jsp" class="link">Home</a><a href="logout" class="link">Logout</a></div>
</div>

<div class="wrap">
  <% if (msg != null) { %><div class="banner success"><%= msg %></div><% } %>
  <% if (err != null) { %><div class="banner error"><%= err %></div><% } %>

  <div class="note">
    ⚠️ Minimum <b>3 teams</b> and <b>11 players per team</b> are required to generate fixtures.
  </div>

  <% if (tournaments == null || tournaments.isEmpty()) { %>
    <p class="empty">No tournaments found.</p>
  <% } else { %>

  <div class="scroll-row">
    <% for (Map<String,Object> row : tournaments) {
         Tournament t = (Tournament) row.get("tournament");
         List<Map<String,Object>> teams = (List<Map<String,Object>>) row.get("teams");
         boolean allReady = true;
         int eligible = 0;
         for (Map<String,Object> team : teams) {
             int count = (Integer) team.get("players");
             if (count >= 11) eligible++;
             else allReady = false;
         }
    %>
      <div class="tour-card">
        <div class="tour-title"><%= t.getName() %> — <%= t.getFormat() %></div>

        <div class="team-list">
          <% for (Map<String,Object> team : teams) {
               String name = (String) team.get("teamName");
               int count = (Integer) team.get("players");
          %>
            <div class="team <%= count < 11 ? "low" : "" %>">
              <%= name %> (<%= count %>/11)
            </div>
          <% } %>
        </div>

        <form method="get" action="fixturesgen">
          <input type="hidden" name="tid" value="<%= t.getId() %>">
          <label for="venue" style="font-size:0.9rem;color:var(--muted);margin-right:8px;">Venue:</label>
          <select name="venue" required>
            <option value="">-- Choose Stadium --</option>
            <% for (Stadium s : Stadium.values()) { %>
              <option value="<%= s.getFullName() %>"><%= s.getFullName() %></option>
            <% } %>
          </select>
          <button type="submit" <%= (eligible < 3 || !allReady) ? "disabled" : "" %>>
            Generate Fixtures
          </button>
        </form>
      </div>
    <% } %>
  </div>
  <% } %>
</div>
</body>
</html>
