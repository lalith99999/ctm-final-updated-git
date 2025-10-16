<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="java.util.*, com.ctm.model.Match, com.ctm.model.Tournament" %>
<%
  String role = (String) session.getAttribute("role");
  if (role == null || !"admin".equalsIgnoreCase(role)) {
      response.sendRedirect("index.jsp");
      return;
  }

  // Prevent stale cache
  response.setHeader("Cache-Control","no-cache,no-store,must-revalidate");
  response.setHeader("Pragma","no-cache");
  response.setDateHeader("Expires",0);

  String msg = (String) request.getAttribute("msg");
  String err = (String) request.getAttribute("err");
  String mode = (String) request.getAttribute("mode");

  List<Map<String,Object>> tournaments = (List<Map<String,Object>>) request.getAttribute("tournaments");
  List<Match> matches = (List<Match>) request.getAttribute("matches");
  Match match = (Match) request.getAttribute("match");
  Tournament tour = (Tournament) request.getAttribute("tournament");
  Integer target = (Integer) request.getAttribute("target");

  boolean firstLocked = false, secondLocked = false;
  if (match != null) {
      try {
          firstLocked = match.getARuns() > 0;
          secondLocked = match.getBRuns() > 0;
      } catch (Exception e) {}
  }
%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>Update Innings (Admin)</title>
<style>
:root {
  --bg-main: linear-gradient(160deg,#0d1b2a,#1e3a8a);
  --panel: rgba(15,23,42,0.95);
  --accent:#3b82f6;
  --accent-hover:#60a5fa;
  --success:#22c55e;
  --danger:#ef4444;
  --muted:#94a3b8;
  --text:#f8fafc;
  --radius:12px;
  --shadow:0 4px 20px rgba(0,0,0,0.4);
  --font:"Poppins","Segoe UI",sans-serif;
}
body {
  background:var(--bg-main);
  color:var(--text);
  font-family:var(--font);
  margin:0;
  min-height:100vh;
}
.top {
  display:flex;
  justify-content:space-between;
  align-items:center;
  background:var(--panel);
  padding:16px 24px;
  border-bottom:2px solid var(--accent);
  box-shadow:var(--shadow);
}
.brand {
  font-size:1.4rem;
  font-weight:700;
  color:var(--accent);
}
.link {
  color:white;
  text-decoration:none;
  background:var(--accent);
  padding:8px 14px;
  border-radius:var(--radius);
  font-weight:600;
  margin-left:8px;
  transition:0.3s;
}
.link:hover {
  background:var(--accent-hover);
  box-shadow:0 0 10px rgba(96,165,250,0.5);
}
.wrap {
  width:90%;
  max-width:1000px;
  margin:40px auto;
  background:var(--panel);
  border-radius:var(--radius);
  padding:30px;
  box-shadow:var(--shadow);
}
.msg {
  padding:12px;
  border-radius:var(--radius);
  text-align:center;
  margin-bottom:15px;
  font-weight:600;
}
.msg.ok { background:rgba(34,197,94,0.15); border-left:5px solid var(--success); }
.msg.err { background:rgba(239,68,68,0.15); border-left:5px solid var(--danger); }
h2,h3 { color:var(--accent-hover); text-align:center; }
.btn {
  background:var(--accent);
  color:white;
  border:none;
  border-radius:var(--radius);
  padding:10px 16px;
  font-weight:600;
  cursor:pointer;
  transition:0.3s;
}
.btn:hover { background:var(--accent-hover); }
table {
  width:100%;
  border-collapse:collapse;
  margin-top:15px;
}
th,td {
  border-bottom:1px solid rgba(255,255,255,0.1);
  padding:10px;
  text-align:center;
}
th {
  background:rgba(30,58,138,0.9);
  text-transform:uppercase;
  font-size:0.85rem;
}
tr:hover { background:rgba(37,99,235,0.15); }
.score-container {
  display:grid;
  grid-template-columns:1fr 1fr;
  gap:20px;
  margin-top:20px;
}
.scorebox {
  background:rgba(30,41,59,0.9);
  padding:20px;
  border-radius:var(--radius);
}
.scorebox.locked { opacity:0.6; pointer-events:none; }
label { display:block; margin-top:6px; color:var(--muted); font-weight:600; }
input[type=number] {
  width:100%;
  padding:8px;
  border-radius:var(--radius);
  border:1px solid #334155;
  background:rgba(15,23,42,0.85);
  color:var(--text);
  margin-top:4px;
}
input:focus { border-color:var(--accent); outline:none; }
@media(max-width:800px){
  .score-container{grid-template-columns:1fr;}
}
</style>       
<script>
window.addEventListener("pageshow", e => { if(e.persisted) window.location.reload(); });

function validateInnings(form, phase){
  const runs = +form.runs.value;
  const wkts = +form.wickets.value;
  const overs = +form.overs.value;

  if(phase === 'first'){
    if(wkts < 10 && overs < 20){
      alert("If not all out, 20 overs must be completed in the first innings.");
      return false;
    }
  } else if(phase === 'second'){
    const target = +form.target.value;
    if(runs > target + 5){
      alert("Runs cannot exceed target + 5.");
      return false;
    }
  }
  return true;
}
function goBack(){ window.history.back(); }
</script>
</head>
<body>
<div class="top">
  <div class="brand">⚙️ Update Innings</div>
  <div>
    <a href="adminmain.jsp" class="link">Home</a>
    <a href="logout" class="link">Logout</a>
  </div>
</div>

<div class="wrap">
  <% if(msg!=null){ %><div class="msg ok">🏆 <%= msg %></div><% } %>
  <% if(err!=null){ %><div class="msg err">❌ <%= err %></div><% } %>

  <% if("tournaments".equals(mode)){ %>
    <h2>All Tournaments</h2>
    <table>
      <tr><th>ID</th><th>Name</th><th>Live Matches</th><th>Action</th></tr>
      <% if(tournaments==null||tournaments.isEmpty()){ %>
        <tr><td colspan="4">No tournaments found.</td></tr>
      <% } else { for(Map<String,Object> t: tournaments){ %>
        <tr>
          <td><%= t.get("id") %></td>
          <td><%= t.get("name") %></td>
          <td><%= t.get("liveCount") %></td>
          <td><a class="btn" href="updateinnings?action=matches&tid=<%= t.get("id") %>">View Matches</a></td>
        </tr>
      <% } } %>
    </table>

  <% } else if("matches".equals(mode)){ %>
    <h2>Ongoing Matches — <%= tour!=null?tour.getName():"" %></h2>
    <table>
      <tr><th>ID</th><th>Match</th><th>Status</th><th>Action</th></tr>
      <% if(matches==null||matches.isEmpty()){ %>
        <tr><td colspan="4">No ongoing matches.</td></tr>
      <% } else {
        for(Match m:matches){ %>
          <tr>
            <td><%= m.getMatchId() %></td>
            <td><%= m.getTeam1Name() %> vs <%= m.getTeam2Name() %></td>
            <td><%= m.getStatus()!=null?m.getStatus().name():"" %></td>
            <td><a class="btn" href="updateinnings?action=form&matchId=<%= m.getMatchId() %>">Update Innings</a></td>
          </tr>
      <% } } %>
    </table>
    <div style="text-align:center;margin-top:20px;">
      <button class="btn" onclick="goBack()">⬅ Back</button>
    </div>

  <% } else if("form".equals(mode) && match!=null){ %>
    <h2><%= match.getTeam1Name() %> vs <%= match.getTeam2Name() %></h2>
    <% if(target!=null && target>0){ %>
      <h3>Target for Second Innings: <%= target %> runs</h3>
    <% } %>

    <div class="score-container">
      <div class="scorebox <%= firstLocked ? "locked" : "" %>">
        <h3>First Innings</h3>
        <form method="post" action="updateinnings" onsubmit="return validateInnings(this,'first')">
          <input type="hidden" name="phase" value="first">
          <input type="hidden" name="matchId" value="<%= match.getMatchId() %>">
          <input type="hidden" name="tid" value="<%= match.getTournamentId() %>">
          <label>Total Runs</label><input type="number" name="runs" min="0" required>
          <label>Wickets</label><input type="number" name="wickets" min="0" max="10" required>
          <label>Overs</label><input type="number" name="overs" min="0" max="20" step="0.1" required>
          <label>Extras</label><input type="number" name="extras" min="0" required>
          <button class="btn">Lock First Innings</button>
        </form>
      </div>

      <div class="scorebox <%= !firstLocked ? "locked" : "" %>">
        <h3>Second Innings</h3>
        <form method="post" action="updateinnings" onsubmit="return validateInnings(this,'second')">
          <input type="hidden" name="phase" value="second">
          <input type="hidden" name="matchId" value="<%= match.getMatchId() %>">
          <input type="hidden" name="tid" value="<%= match.getTournamentId() %>">
          <input type="hidden" name="target" value="<%= target!=null?target:0 %>">
          <label>Total Runs</label><input type="number" name="runs" min="0" required>
          <label>Wickets</label><input type="number" name="wickets" min="0" max="10" required>
          <label>Overs</label><input type="number" name="overs" min="0" max="20" step="0.1" required>
          <label>Extras</label><input type="number" name="extras" min="0" required>
          <button class="btn">Lock Second Innings</button>
        </form>
      </div>
    </div>

    <% if(firstLocked && secondLocked){ %>
      <div style="text-align:center;margin-top:25px;">
        <form method="post" action="updateinnings">
          <input type="hidden" name="phase" value="end">
          <input type="hidden" name="matchId" value="<%= match.getMatchId() %>">
          <input type="hidden" name="tid" value="<%= match.getTournamentId() %>">
          <button class="btn" style="background:#22c55e;">End Match</button>
        </form>
      </div>
    <% } %>
  <% } %>
</div>
</body>
</html>
