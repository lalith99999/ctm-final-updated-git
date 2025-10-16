package com.ctm.servlet;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.ctm.dao.MatchDao;
import com.ctm.dao.ScheduleDao;
import com.ctm.dao.TeamDao;
import com.ctm.dao.TournamentDao;
import com.ctm.daoimpl.MatchDaoImpl;
import com.ctm.daoimpl.ScheduleDaoRoundRobin;
import com.ctm.daoimpl.TeamDaoImpl;
import com.ctm.daoimpl.TournamentDaoImpl;
import com.ctm.model.Match;
import com.ctm.model.MatchStatus;
import com.ctm.model.TeamStanding;
import com.ctm.model.Tournament;

@WebServlet("/fixturesgen")
public class FixturesGenerateServlet extends HttpServlet {

    private final TournamentDao tournamentDao = new TournamentDaoImpl();
    private final TeamDao teamDao = new TeamDaoImpl();
    private final MatchDao matchDao = new MatchDaoImpl();
    private final ScheduleDao scheduler = new ScheduleDaoRoundRobin();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession s = req.getSession(false);
        if (s == null || !"admin".equalsIgnoreCase((String) s.getAttribute("role"))) {
            resp.sendRedirect(req.getContextPath() + "/index.jsp");
            return;
        }

        String tidParam = req.getParameter("tid");
        String venue = req.getParameter("venue");

        List<Map<String, Object>> tournamentStats = new ArrayList<>();

        // For each tournament → collect team and player info
        List<Tournament> allTournaments = tournamentDao.listAllTournaments();
        for (Tournament t : allTournaments) {
            Map<String, Object> data = new HashMap<>();
            data.put("tournament", t);

            List<TeamStanding> teams = tournamentDao.listTeamsInTournament(t.getId());
            List<Map<String, Object>> teamInfo = new ArrayList<>();

            for (TeamStanding team : teams) {
                int playerCount = teamDao.countPlayersOfTeam(team.getTeamId());
                Map<String, Object> entry = new HashMap<>();
                entry.put("teamName", team.getName());
                entry.put("players", playerCount);
                teamInfo.add(entry);
            }
            data.put("teams", teamInfo);
            data.put("fixturesExist", tournamentDao.fixturesExist(t.getId()));

            tournamentStats.add(data);
        }

        req.setAttribute("tournamentStats", tournamentStats);

        // === If user just opened the page (no tid param) ===
        if (tidParam == null) {
            req.getRequestDispatcher("/admin_fixtures.jsp").forward(req, resp);
            return;
        }

        // === Parse tournament ID ===
        long tournamentId;
        try {
            tournamentId = Long.parseLong(tidParam);
        } catch (NumberFormatException e) {
            req.setAttribute("err", "Invalid tournament ID.");
            req.getRequestDispatcher("/admin_fixtures.jsp").forward(req, resp);
            return;
        }

        Optional<Tournament> opt = tournamentDao.findTournament(tournamentId);
        if (!opt.isPresent()) {
            req.setAttribute("err", "Tournament not found.");
            req.getRequestDispatcher("/admin_fixtures.jsp").forward(req, resp);
            return;
        }

        Tournament t = opt.get();

        // === If fixtures already exist ===
        if (tournamentDao.fixturesExist(tournamentId)) {
            List<Match> existing = matchDao.findByTournament(tournamentId);
            req.setAttribute("msg", "Fixtures already generated for " + t.getName());
            req.setAttribute("scheduledMatches", existing);
            req.getRequestDispatcher("/admin_fixtures.jsp").forward(req, resp);
            return;
        }

        // === Validate teams ===
        List<TeamStanding> teams = tournamentDao.listTeamsInTournament(tournamentId);
        if (teams.size() < 3) {
            req.setAttribute("err", "At least 3 teams are required to generate fixtures.");
            req.getRequestDispatcher("/admin_fixtures.jsp").forward(req, resp);
            return;
        }

        for (TeamStanding team : teams) {
            int count = teamDao.countPlayersOfTeam(team.getTeamId());
            if (count < 11) {
                req.setAttribute("err", "Team " + team.getName() + " has only " + count + " players (11 required).");
                req.getRequestDispatcher("/admin_fixtures.jsp").forward(req, resp);
                return;
            }
        }

        // === Generate fixtures ===
        if (venue == null || venue.trim().isEmpty()) venue = "Default Venue";
        LocalDateTime now = LocalDateTime.now();
        scheduler.generateSchedule(tournamentId, now, venue);

        List<Match> allMatches = matchDao.findByTournament(tournamentId);
        List<Match> scheduled = allMatches.stream()
                .filter(m -> m.getStatus() == MatchStatus.SCHEDULED)
                .collect(Collectors.toList());

        req.setAttribute("msg", "Fixtures successfully generated for " + t.getName() + ".");
        req.setAttribute("scheduledMatches", scheduled);
        req.getRequestDispatcher("/admin_fixtures.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        doGet(req, resp);
    }
}
