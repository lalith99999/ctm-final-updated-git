// File: com/ctm/servlet/TournamentDetailsServlet.java
// Maps: /tournamentdetails
// One page: right 30–35% scroll with teams+players; left shows today's fixtures,
// live/mid/finished, scheduled, then points table.

package com.ctm.servlet;

import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.ctm.dao.MatchDao;
import com.ctm.dao.TeamDao;
import com.ctm.daoimpl.MatchDaoImpl;
import com.ctm.daoimpl.TeamDaoImpl;
import com.ctm.daoimpl.TournamentDaoImpl;
import com.ctm.model.Match;
import com.ctm.model.MatchStatus;
import com.ctm.model.Player;
import com.ctm.model.TeamStanding;
import com.ctm.model.Tournament;
import com.ctm.util.DaoUtil;

@WebServlet("/tournamentdetails")
public class TournamentDetailsServlet extends HttpServlet {

    private final TournamentDaoImpl tournamentDao = new TournamentDaoImpl();
    private final MatchDao matchDao = new MatchDaoImpl();
    private final TeamDao teamDao = new TeamDaoImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession s = req.getSession(false);
        if (s == null || !"viewer".equalsIgnoreCase(String.valueOf(s.getAttribute("role")))) {
            resp.sendRedirect("index.jsp");
            return;
        }

        long tid = parseLong(req.getParameter("tid"));
        if (tid <= 0L) {
            resp.sendRedirect("viewtournament");
            return;
        }

        Tournament tournament = tournamentDao.findTournament(tid).orElse(null);
        if (tournament == null) {
            resp.sendRedirect("viewtournament?err=Tournament+not+found");
            return;
        }

        // Today’s scheduled fixtures (already provided by DAO)
        List<Map<String,Object>> todayFixtures = matchDao.getTodayMatches(tid);

        // All matches -> partition by status
        List<Match> all = matchDao.findByTournament(tid);
        List<Match> scheduled = new ArrayList<>();
        List<Match> live = new ArrayList<>();
        List<Match> mid = new ArrayList<>();
        List<Match> finished = new ArrayList<>();

        for (Match m : all) {
            if (m.getStatus() == null) continue;
            MatchStatus st = m.getStatus();
            switch (st) {
                case SCHEDULED: scheduled.add(m); break;
                case LIVE:      live.add(m); break;
                case MID:       mid.add(m); break;
                case FINISHED:  finished.add(m); break;
                default: break;
            }
        }

        // Teams enrolled + their players
        List<TeamStanding> enrolled = tournamentDao.listTeamsInTournament(tid);
        // Preserve insertion order for stable rendering
        LinkedHashMap<String, List<Player>> teamsPlayers = new LinkedHashMap<String, List<Player>>();
        for (TeamStanding ts : enrolled) {
            List<Player> players = teamDao.listPlayersOfTeam(ts.getTeamId());
            teamsPlayers.put(ts.getName(), players);
        }

        // Standings table from tournament_points (fallback-safe: empty list if table absent)
        List<Map<String,Object>> standings = loadStandings(tid);

        req.setAttribute("tournament", tournament);
        req.setAttribute("todayFixtures", todayFixtures);
        req.setAttribute("liveMatches", live);
        req.setAttribute("midMatches", mid);
        req.setAttribute("scheduledMatches", scheduled);
        req.setAttribute("finishedMatches", finished);
        req.setAttribute("pointsTable", standings);          // name, played, won, lost, tied, points, nrr
        req.setAttribute("teamsPlayers", teamsPlayers);      // Map<String teamName, List<Player>>

        req.getRequestDispatcher("tournament_details.jsp").forward(req, resp);
    }

    private List<Map<String,Object>> loadStandings(long tournamentId) {
        final String SQL =
            "SELECT tp.team_id, t.name AS team_name, tp.played, tp.won, tp.lost, tp.tied, tp.points, NVL(tp.nrr,0) AS nrr " +
            "FROM tournament_points tp JOIN teams t ON t.team_id = tp.team_id " +
            "WHERE tp.tournament_id=? " +
            "ORDER BY tp.points DESC, tp.won DESC, t.name ASC";
        List<Map<String,Object>> rows = new ArrayList<Map<String,Object>>();
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            ps = DaoUtil.getMyPreparedStatement(SQL);
            if (ps == null) return rows;
            ps.setLong(1, tournamentId);
            rs = ps.executeQuery();
            while (rs.next()) {
                Map<String,Object> m = new HashMap<String,Object>();
                m.put("teamId", rs.getLong("team_id"));
                m.put("teamName", rs.getString("team_name"));
                m.put("played", rs.getInt("played"));
                m.put("won", rs.getInt("won"));
                m.put("lost", rs.getInt("lost"));
                m.put("tied", rs.getInt("tied"));
                m.put("points", rs.getInt("points"));
                m.put("nrr", rs.getBigDecimal("nrr"));
                rows.add(m);
            }
        } catch (SQLException e) {
            // If the table/view isn't present yet, fail soft
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException ignore) {}
            try { if (ps != null) ps.close(); } catch (SQLException ignore) {}
        }
        return rows;
    }

    private long parseLong(String v) {
        try { return Long.parseLong(v); } catch (Exception e) { return 0L; }
    }
}
