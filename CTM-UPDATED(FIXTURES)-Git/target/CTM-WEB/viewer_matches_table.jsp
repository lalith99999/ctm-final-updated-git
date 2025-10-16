<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="java.util.*, com.ctm.model.Match, com.ctm.model.MatchStatus" %>
<style>
:root {
  --bg-panel: rgba(15,23,42,0.95);
  --accent: #3b82f6;
  --accent-hover: #60a5fa;
  --text: #f8fafc;
  --muted: #94a3b8;
  --radius: 12px;
  --shadow: 0 4px 18px rgba(0,0,0,0.4);
  --font: "Poppins","Segoe UI",sans-serif;
}

.panel {
  background: var(--bg-panel);
  padding: 24px 28px;
  border-radius: var(--radius);
  box-shadow: var(--shadow);
  margin-bottom: 25px;
  color: var(--text);
  font-family: var(--font);
}

.panel h3 {
  color: var(--accent-hover);
  font-size: 1.3rem;
  margin-bottom: 18px;
  text-shadow: 0 0 8px rgba(59,130,246,0.4);
}

/* === TABLE === */
.table {
  width: 100%;
  border-collapse: collapse;
  border-radius: var(--radius);
  overflow: hidden;
  background: rgba(30,41,59,0.85);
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
  letter-spacing: 0.5px;
}
tr:nth-child(even) td {
  background: rgba(255,255,255,0.03);
}
tr:hover td {
  background: rgba(59,130,246,0.08);
  transition: 0.3s;
}

/* === STATUS COLORS === */
td:nth-child(4) {
  font-weight: 600;
}
td:nth-child(4):contains("LIVE") {
  color: #16a34a;
}
td:nth-child(4):contains("FINISHED") {
  color: #facc15;
}
td:nth-child(4):contains("SCHEDULED") {
  color: var(--accent-hover);
}

/* === EMPTY TEXT === */
p {
  color: var(--muted);
  text-align: center;
  font-style: italic;
  margin: 0;
}

/* === Responsive === */
@media (max-width: 700px) {
  th, td { font-size: 0.85rem; padding: 8px 6px; }
  .panel { padding: 18px; }
}
</style>

<%
  List<Match> data = (List<Match>) request.getAttribute("list");
  String title = (String) request.getAttribute("title");
%>
<div class="panel">
  <h3><%= title %></h3>
  <%
    if (data == null || data.isEmpty()) {
  %>
    <p>No matches.</p>
  <%
    } else {
  %>
  <table class="table">
    <thead><tr><th>Date/Time</th><th>Match</th><th>Venue</th><th>Status</th><th>Result</th></tr></thead>
    <tbody>
    <%
      for (Match m : data) {
        String vs = String.valueOf(m.getTeam1Name()) + " vs " + String.valueOf(m.getTeam2Name());
        String when = (m.getDateTime() == null) ? "-" : m.getDateTime().toString();
        String status = (m.getStatus() == null) ? "-" : m.getStatus().getDisplayName();
        String result = (m.getResult() == null) ? "-" : m.getResult();
    %>
      <tr>
        <td><%= when %></td>
        <td><%= vs %></td>
        <td><%= (m.getVenue()==null?"-":m.getVenue()) %></td>
        <td><%= status %></td>
        <td><%= result %></td>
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
