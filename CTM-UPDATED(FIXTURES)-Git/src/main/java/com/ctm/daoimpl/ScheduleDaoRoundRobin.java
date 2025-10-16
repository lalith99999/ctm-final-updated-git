package com.ctm.daoimpl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.ctm.dao.ScheduleDao;
import com.ctm.model.Match;
import com.ctm.model.MatchStatus;
import com.ctm.util.DaoUtil;

/**
 * Generates all round-robin fixtures on the same system date (today).
 * Removes time portion and sets all datetime fields to today's date at 00:00:00.
 */
public class ScheduleDaoRoundRobin implements ScheduleDao {

    @Override
    public List<Match> generateSchedule(long tournamentId, LocalDateTime start, String venue) {
        List<Match> created = new ArrayList<>();

        try (Connection con = DaoUtil.getMyConnection()) {
            con.setAutoCommit(false);

            // 1️⃣ Load all teams in the tournament
            List<Long> teams = loadTeams(con, tournamentId);
            if (teams.size() < 2) {
                System.out.println("❌ Not enough teams to generate fixtures.");
                return created;
            }

            // 2️⃣ Build round-robin pairs
            List<long[]> fixtures = buildRoundRobinPairs(teams);

            // 3️⃣ Use today's date (00:00:00)
            LocalDate today = LocalDate.now();
            LocalDateTime dateOnly = LocalDateTime.of(today, LocalTime.MIDNIGHT);
            Timestamp ts = Timestamp.valueOf(dateOnly);

            // 4️⃣ Insert all matches on the same date
            long nextId = getNextMatchId(con);
            String sql = "INSERT INTO matches (match_id, tournament_id, team_a_id, team_b_id, "
                       + "venue, status, datetime, "
                       + "a_runs, a_wkts, a_extras, a_overs, "
                       + "b_runs, b_wkts, b_extras, b_overs) "
                       + "VALUES (?, ?, ?, ?, ?, ?, ?, 0, 0, 0, 0, 0, 0, 0, 0)";

            try (PreparedStatement ps = con.prepareStatement(sql)) {
                for (long[] f : fixtures) {
                    if (f[0] <= 0 || f[1] <= 0) continue;
                    nextId++;

                    ps.setLong(1, nextId);
                    ps.setLong(2, tournamentId);
                    ps.setLong(3, f[0]);
                    ps.setLong(4, f[1]);
                    ps.setString(5, venue);
                    ps.setString(6, MatchStatus.SCHEDULED.name());
                    ps.setTimestamp(7, ts);
                    ps.addBatch();

                    // create object for display
                    Match m = new Match();
                    m.setMatchId(nextId);
                    m.setTournamentId(tournamentId);
                    m.setDateTime(dateOnly);
                    m.setStatus(MatchStatus.SCHEDULED);
                    created.add(m);
                }

                ps.executeBatch();
            }

            con.commit();
            System.out.println("✅ Fixtures generated successfully — all on " + today);

        } catch (SQLException e) {
            throw new RuntimeException("Round-robin generation failed: " + e.getMessage(), e);
        }

        return created;
    }

    private List<Long> loadTeams(Connection con, long tournamentId) throws SQLException {
        List<Long> teams = new ArrayList<>();
        String sql = "SELECT team_id FROM tournament_teams WHERE tournament_id = ? ORDER BY team_id";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, tournamentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) teams.add(rs.getLong(1));
            }
        }
        return teams;
    }

    private List<long[]> buildRoundRobinPairs(List<Long> base) {
        List<Long> teams = new ArrayList<>(base);
        if (teams.size() % 2 != 0) teams.add(-1L); // dummy bye

        int n = teams.size();
        int rounds = n - 1;
        int half = n / 2;
        List<long[]> fixtures = new ArrayList<>(rounds * half);

        List<Long> rotating = new ArrayList<>(teams);
        Long fixed = rotating.remove(0);

        for (int r = 0; r < rounds; r++) {
            List<Long> round = new ArrayList<>();
            round.add(fixed);
            round.addAll(rotating);

            for (int i = 0; i < half; i++) {
                long a = round.get(i);
                long b = round.get(n - 1 - i);
                if (a == -1 || b == -1) continue;
                fixtures.add(new long[]{a, b});
            }

            Collections.rotate(rotating, 1);
        }
        return fixtures;
    }

    private long getNextMatchId(Connection con) throws SQLException {
        String sql = "SELECT NVL(MAX(match_id), 0) FROM matches";
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }
}
