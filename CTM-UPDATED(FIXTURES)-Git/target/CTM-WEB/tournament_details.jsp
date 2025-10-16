<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="java.util.*, com.ctm.model.*" %>
<%
  String username = (String) session.getAttribute("username");
  String role = (String) session.getAttribute("role");
  if (username == null || role == null || !"viewer".equalsIgnoreCase(role)) {
      response.sendRedirect("index.jsp"); return;
  }
  response.setHeader("Cache-Control","no-cache, no-store, must-revalidate");
  response.setHeader("Pragma","no-cache");
  response.setDateHeader("Expires",0);

  Tournament tournament = (Tournament) request.getAttribute("tournament");
  List<Map<String,Object>> todayFixtures = (List<Map<String,Object>>) request.getAttribute("todayFixtures");
  List<Match> liveMatches = (List<Match>) request.getAttribute("liveMatches");
  List<Match> midMatches = (List<Match>) request.getAttribute("midMatches");
  List<Match> scheduledMatches = (List<Match>) request.getAttribute("scheduledMatches");
  List<Match> finishedMatches = (List<Match>) request.getAttribute("finishedMatches");
  List<Map<String,Object>> points = (List<Map<String,Object>>) request.getAttribute("pointsTable");
  Map<String, List<Player>> teamsPlayers = (Map<String, List<Player>>) request.getAttribute("teamsPlayers");
%>
<!DOCTYPE html>
<html>
<head>
  <meta charset="UTF-8">
  <title><%= tournament.getName() %> – Overview</title>
  <style>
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

/* === BASE === */
body.page {
  margin: 0;
  background: var(--bg-main);
  color: var(--text);
  font-family: var(--font);
  min-height: 100vh;
  padding: 25px;
}

/* === CARD CONTAINER === */
.card {
  background: var(--card-bg);
  padding: 30px 40px;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  width: 95%;
  margin: 0 auto;
  animation: fadeIn 0.6s ease;
}
@keyframes fadeIn {
  from {opacity: 0; transform: translateY(-10px);}
  to {opacity: 1; transform: translateY(0);}
}

/* === TITLE === */
h2 {
  text-align: center;
  color: var(--accent-hover);
  font-size: 1.7rem;
  margin-bottom: 25px;
  text-shadow: 0 0 10px rgba(59,130,246,0.5);
}

/* === LAYOUT === */
.layout {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}
.left {
  flex: 0 0 68%;
}
.right {
  flex: 0 0 32%;
  position: sticky;
  top: 25px;
  height: calc(100vh - 140px);
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: var(--accent-hover) rgba(15,23,42,0.4);
}
.right::-webkit-scrollbar {
  width: 6px;
}
.right::-webkit-scrollbar-thumb {
  background: var(--accent);
  border-radius: 6px;
}

/* === PANELS === */
.panel {
  background: rgba(30,41,59,0.85);
  padding: 20px 25px;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  margin-bottom: 20px;
}
.panel h3 {
  color: var(--accent-hover);
  font-size: 1.2rem;
  margin-bottom: 14px;
  border-left: 4px solid var(--accent);
  padding-left: 10px;
}

/* === TABLE === */
.table {
  width: 100%;
  border-collapse: collapse;
  border-radius: var(--radius);
  overflow: hidden;
  background: rgba(15,23,42,0.9);
  box-shadow: var(--shadow);
}
th, td {
  padding: 10px 12px;
  text-align: center;
  font-size: 0.95rem;
}
th {
  background: rgba(59,130,246,0.25);
  color: var(--accent-hover);
  text-transform: uppercase;
}
tr:nth-child(even) td {
  background: rgba(255,255,255,0.03);
}
tr:hover td {
  background: rgba(59,130,246,0.08);
  transition: 0.3s;
}
p {
  color: var(--muted);
  font-style: italic;
  margin: 0;
}

/* === TEAMS & PLAYERS SECTION === */
.team {
  margin-bottom: 18px;
  border: 1px solid rgba(59,130,246,0.3);
  border-radius: var(--radius);
  padding: 12px 15px;
  background: rgba(30,41,59,0.85);
  transition: 0.3s;
}
.team:hover {
  border-color: var(--accent-hover);
  box-shadow: 0 0 12px rgba(96,165,250,0.5);
}
.title {
  font-size: 1.05rem;
  font-weight: 700;
  color: var(--accent-hover);
  margin-bottom: 5px;
}
.players {
  list-style-type: circle;
  padding-left: 18px;
  margin: 0;
  color: var(--muted);
  font-size: 0.9rem;
}

/* === SCROLLBAR & RESPONSIVE === */
@media (max-width: 1000px) {
  .layout {
    flex-direction: column;
  }
  .left, .right {
    max-width: 100%;
    flex: 1;
  }
  .right {
    position: static;
    height: auto;
  }
}
</style>
  </style>
</head>
<body class="page">
  <div class="card">
    <h2><%= tournament.getName() %> — Tournament</h2>
    <div class="layout">

      <!-- LEFT COLUMN -->
      <div class="left">
        <div class="panel section">
          <h3>Today’s Scheduled Fixtures</h3>
          <%
            if (todayFixtures == null || todayFixtures.isEmpty()) {
          %>
            <p>No fixtures scheduled today.</p>
          <%
            } else {
          %>
          <table class="table">
            <thead><tr><th>Match</th><th>Venue</th><th>Date</th></tr></thead>
            <tbody>
              <%
                for (Map<String,Object> m : todayFixtures) {
                  String a = String.valueOf(m.get("aName"));
                  String b = String.valueOf(m.get("bName"));
                  String venue = String.valueOf(m.get("venue"));
                  String dt = String.valueOf(m.get("datetime"));
              %>
                <tr>
                  <td><%= a %> vs <%= b %></td>
                  <td><%= venue %></td>
                  <td><%= dt %></td>
                </tr>
              <%
                }
              %>
            </tbody>
          </table>
          <%
            }
          %>
        </div>

        <div class="panel section">
          <h3>Live / Mid-Innings</h3>
          <%
            List<Match> liveMid = new ArrayList<Match>();
            if (liveMatches != null) liveMid.addAll(liveMatches);
            if (midMatches  != null) liveMid.addAll(midMatches);
            request.setAttribute("list", liveMid);
            request.setAttribute("title", "");
          %>
          <jsp:include page="viewer_matches_table.jsp"/>
        </div>

        <div class="panel section">
          <h3>Upcoming (Scheduled)</h3>
          <%
            request.setAttribute("list", scheduledMatches);
            request.setAttribute("title", "");
          %>
          <jsp:include page="viewer_matches_table.jsp"/>
        </div>

        <div class="panel section">
          <h3>Finished Matches</h3>
          <%
            request.setAttribute("list", finishedMatches);
            request.setAttribute("title", "");
          %>
          <jsp:include page="viewer_matches_table.jsp"/>
        </div>

        <div class="panel section">
          <h3>Points Table</h3>
          <%
            if (points == null || points.isEmpty()) {
          %>
            <p>No points available.</p>
          <%
            } else {
          %>
            <table class="table">
              <thead>
                <tr><th>Team</th><th>P</th><th>W</th><th>L</th><th>T</th><th>Pts</th><th>NRR</th></tr>
              </thead>
              <tbody>
                <%
                  for (Map<String,Object> r : points) {
                %>
                  <tr>
                    <td><%= String.valueOf(r.get("teamName")) %></td>
                    <td><%= r.get("played") %></td>
                    <td><%= r.get("won") %></td>
                    <td><%= r.get("lost") %></td>
                    <td><%= r.get("tied") %></td>
                    <td><%= r.get("points") %></td>
                    <td><%= r.get("nrr") %></td>
                  </tr>
                <%
                  }
                %>
              </tbody>
            </table>
          <%
            }
          %>
        </div>
      </div>

      <!-- RIGHT COLUMN -->
      <div class="right">
        <div class="panel">
          <h3>Teams & Players</h3>
          <%
            if (teamsPlayers == null || teamsPlayers.isEmpty()) {
          %>
            <p>No teams enrolled.</p>
          <%
            } else {
              for (Map.Entry<String, List<Player>> e : teamsPlayers.entrySet()) {
          %>
            <div class="team">
              <div class="title"><%= e.getKey() %></div>
              <ul class="players">
                <%
                  for (Player p : e.getValue()) {
                %>
                  <li><%= p.getName() %> — <%= p.getType() %></li>
                <%
                  }
                %>
              </ul>
            </div>
          <%
              }
            }
          %>
        </div>
      </div>

    </div>
  </div>
</body>
</html>
