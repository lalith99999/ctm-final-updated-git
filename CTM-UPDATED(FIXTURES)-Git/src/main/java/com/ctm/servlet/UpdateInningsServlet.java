package com.ctm.servlet;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.ctm.dao.MatchDao;
import com.ctm.daoimpl.MatchDaoImpl;
import com.ctm.daoimpl.TournamentDaoImpl;
import com.ctm.model.Match;
import com.ctm.model.Tournament;

@WebServlet("/updateinnings")
public class UpdateInningsServlet extends HttpServlet {

    private final MatchDao matchDao = new MatchDaoImpl();
    private final TournamentDaoImpl tournamentDao = new TournamentDaoImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession s = req.getSession(false);
        if (s == null || !"admin".equalsIgnoreCase(String.valueOf(s.getAttribute("role")))) {
            resp.sendRedirect("index.jsp");
            return;
        }

        // 🔒 Prevent cache issues
        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        if (req.getParameter("msg") != null)
            req.setAttribute("msg", req.getParameter("msg"));
        if (req.getParameter("err") != null)
            req.setAttribute("err", req.getParameter("err"));

        String action = req.getParameter("action");
        if (action == null)
            action = "tournaments";

        switch (action) {
            case "matches": {
                long tid = parseLong(req.getParameter("tid"));
                Tournament t = tournamentDao.findTournament(tid).orElse(null);
                req.setAttribute("mode", "matches");
                req.setAttribute("tournament", t);
                req.setAttribute("matches", matchDao.getLiveMatchesByTournament(tid));
                break;
            }

            case "form": {
                long matchId = parseLong(req.getParameter("matchId"));
                Optional<Match> opt = matchDao.findMatch(matchId);
                if (!opt.isPresent()) {
                    resp.sendRedirect("updateinnings?err=" + enc("Match not found"));
                    return;
                }

                Match m = opt.get();
                Tournament t = tournamentDao.findTournament(m.getTournamentId()).orElse(null);

                Long firstTeam = m.getFirstInningsTeamId();
                if (firstTeam == null && m.getTossWinnerTeamId() != null && m.getTossDecision() != null) {
                    firstTeam = m.getTossDecision().name().equalsIgnoreCase("BAT")
                            ? m.getTossWinnerTeamId()
                            : (m.getTossWinnerTeamId() == m.getTeam1Id() ? m.getTeam2Id() : m.getTeam1Id());
                }

                req.setAttribute("mode", "form");
                req.setAttribute("match", m);
                req.setAttribute("tournament", t);
                req.setAttribute("firstTeamId", firstTeam);
                req.setAttribute("target", computeTarget(m, firstTeam));
                break;
            }

            default:
                req.setAttribute("mode", "tournaments");
                req.setAttribute("tournaments", matchDao.liveTournamentCounts());
        }

        req.getRequestDispatcher("admin_update_innings.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession s = req.getSession(false);
        if (s == null || !"admin".equalsIgnoreCase(String.valueOf(s.getAttribute("role")))) {
            resp.sendRedirect("index.jsp");
            return;
        }

        String phase = req.getParameter("phase");
        long matchId = parseLong(req.getParameter("matchId"));
        long tid = parseLong(req.getParameter("tid"));

        try {
            // ---------- FIRST INNINGS ----------
            if ("first".equalsIgnoreCase(phase)) {
                Match m = matchDao.findMatch(matchId).orElse(null);
                if (m == null) {
                    redirectErr(resp, matchId, "Match not found");
                    return;
                }

                long battingTeamId = (m.getTossWinnerTeamId() != null && m.getTossDecision() != null)
                        ? (m.getTossDecision().name().equalsIgnoreCase("BAT") ? m.getTossWinnerTeamId()
                                : (m.getTossWinnerTeamId() == m.getTeam1Id() ? m.getTeam2Id() : m.getTeam1Id()))
                        : m.getTeam1Id();

                int runs = parseInt(req.getParameter("runs"));
                int wickets = parseInt(req.getParameter("wickets"));
                int extras = parseInt(req.getParameter("extras"));
                double overs = parseOvers(req.getParameter("overs"));

                if (wickets < 10 && overs < 20.0) {
                    redirectErr(resp, matchId, "If not all out, 20 overs must be completed in first innings.");
                    return;
                }

                boolean ok = matchDao.lockFirstInnings(matchId, battingTeamId, runs, wickets, overs, extras);
                if (ok)
                    redirect(resp, "updateinnings?action=form&matchId=" + matchId +
                            "&msg=" + enc("First innings locked successfully!"));
                else
                    redirectErr(resp, matchId, "Unable to lock first innings");
                return;
            }

            // ---------- SECOND INNINGS ----------
            if ("second".equalsIgnoreCase(phase)) {
                int runs = parseInt(req.getParameter("runs"));
                int wickets = parseInt(req.getParameter("wickets"));
                int extras = parseInt(req.getParameter("extras"));
                double overs = parseOvers(req.getParameter("overs"));
                int target = parseInt(req.getParameter("target"));

                if (runs > target + 5) {
                    redirectErr(resp, matchId, "Runs cannot exceed target + 5");
                    return;
                }

                boolean ok = matchDao.lockSecondInnings(matchId, runs, wickets, overs, extras);
                if (ok)
                    redirect(resp, "updateinnings?action=form&matchId=" + matchId +
                            "&msg=" + enc("Second innings locked successfully!"));
                else
                    redirectErr(resp, matchId, "Unable to lock second innings");
                return;
            }

            // ---------- END MATCH ----------
            if ("end".equalsIgnoreCase(phase)) {
                Match m = matchDao.findMatch(matchId).orElse(null);
                if (m == null || m.getARuns() == 0 || m.getBRuns() == 0) {
                    redirectErr(resp, matchId, "Both innings must be locked before ending the match.");
                    return;
                }

                boolean ok = matchDao.endMatch(matchId);
                String msg;
                if (ok) {
                    Match ended = matchDao.findMatch(matchId).orElse(null);
                    msg = (ended != null && ended.getResult() != null)
                            ? "Match ended: " + ended.getResult()
                            : "Match ended successfully!";

                    // 🏆 Auto-check if tournament is now complete
                    new TournamentDaoImpl().declareWinnerIfFinished(m.getTournamentId());
                } else {
                    msg = "Unable to end match";
                }

                redirect(resp, "updateinnings?action=matches&tid=" + tid + "&msg=" + enc(msg));
                return;
            }

        } catch (Exception e) {
            e.printStackTrace();
            redirectErr(resp, matchId, "Unexpected error occurred");
        }
    }

    // ---------- Utility ----------
    private Integer computeTarget(Match m, Long firstTeamId) {
        if (firstTeamId == null) return null;
        int runs = (firstTeamId == m.getTeam1Id()) ? m.getARuns() : m.getBRuns();
        return runs > 0 ? runs + 1 : null;
    }

    private void redirect(HttpServletResponse resp, String url) throws IOException {
        resp.sendRedirect(url);
    }

    private void redirectErr(HttpServletResponse resp, long matchId, String msg) throws IOException {
        resp.sendRedirect("updateinnings?action=form&matchId=" + matchId + "&err=" + enc(msg));
    }

    private String enc(String v) throws UnsupportedEncodingException {
        return URLEncoder.encode(v, StandardCharsets.UTF_8.toString());
    }

    private long parseLong(String v) { try { return Long.parseLong(v); } catch (Exception e) { return 0; } }
    private int parseInt(String v) { try { return Integer.parseInt(v); } catch (Exception e) { return 0; } }
    private double parseOvers(String v) { try { return Double.parseDouble(v); } catch (Exception e) { return 0.0; } }
}
