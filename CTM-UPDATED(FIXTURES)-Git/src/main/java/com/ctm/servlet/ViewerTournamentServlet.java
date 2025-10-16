package com.ctm.servlet;

import java.io.IOException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import com.ctm.dao.TournamentDao;
import com.ctm.daoimpl.TournamentDaoImpl;
import com.ctm.model.Tournament;

@WebServlet("/viewtournament")
public class ViewerTournamentServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final TournamentDao tournamentDao = new TournamentDaoImpl();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        HttpSession s = req.getSession(false);
        if (s == null || !"viewer".equalsIgnoreCase(String.valueOf(s.getAttribute("role")))) {
            resp.sendRedirect("index.jsp");
            return;
        }

        // Prevent caching
        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        // Fetch all tournaments
        List<Tournament> tournaments = tournamentDao.listAllTournaments();

        // ✅ Trigger winner check/update silently (no need for winner field in model)
        TournamentDaoImpl daoImpl = (TournamentDaoImpl) tournamentDao;
        for (Tournament t : tournaments) {
            daoImpl.declareWinnerIfFinished(t.getId());
        }

        // Forward to viewer JSP
        req.setAttribute("tournaments", tournaments);
        req.getRequestDispatcher("usermain.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        doGet(req, resp);
    }
}
