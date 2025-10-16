package com.ctm.daoimpl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.ctm.dao.MatchDao;
import com.ctm.model.Match;
import com.ctm.model.MatchStatus;
import com.ctm.model.TossDecision;
import com.ctm.util.DaoUtil;

public class MatchDaoImpl implements MatchDao {


    @Override
    public Map<Long, Integer> todayScheduledCountMap() {
        String sql = "SELECT tournament_id, COUNT(*) AS cnt "
                   + "FROM matches WHERE status=? AND TRUNC(datetime)=TRUNC(SYSDATE) "
                   + "GROUP BY tournament_id";
        Map<Long, Integer> map = new HashMap<>();
        try (PreparedStatement ps = DaoUtil.getMyPreparedStatement(sql)) {
            ps.setString(1, MatchStatus.SCHEDULED.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getLong("tournament_id"), rs.getInt("cnt"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    @Override
    public List<Map<String, Object>> getTodayMatches(long tournamentId) {
        String sql = "SELECT m.match_id AS id, m.team_a_id AS aId, m.team_b_id AS bId, "
                   + "ta.name AS aName, tb.name AS bName, m.venue, "
                   + "TO_CHAR(m.datetime,'DD-MON-YYYY') AS dt "
                   + "FROM matches m "
                   + "JOIN teams ta ON ta.team_id = m.team_a_id "
                   + "JOIN teams tb ON tb.team_id = m.team_b_id "
                   + "WHERE m.tournament_id=? AND m.status=? "
                   + "AND TRUNC(m.datetime)=TRUNC(SYSDATE) "
                   + "ORDER BY m.datetime, m.match_id";
        List<Map<String, Object>> list = new ArrayList<>();
        try (PreparedStatement ps = DaoUtil.getMyPreparedStatement(sql)) {
            ps.setLong(1, tournamentId);
            ps.setString(2, MatchStatus.SCHEDULED.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", rs.getLong("id"));
                    m.put("aId", rs.getLong("aId"));
                    m.put("bId", rs.getLong("bId"));
                    m.put("aName", rs.getString("aName"));
                    m.put("bName", rs.getString("bName"));
                    m.put("venue", rs.getString("venue"));
                    m.put("datetime", rs.getString("dt"));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean startMatch(long matchId, long tossWinnerId, String tossDecision) {
        String fetchSql = "SELECT team_a_id, team_b_id FROM matches WHERE match_id=? AND status='SCHEDULED'";
        String updateSql = "UPDATE matches SET toss_winner_id=?, toss_decision=?, first_innings_team_id=?, status='LIVE' "
                         + "WHERE match_id=? AND status='SCHEDULED'";

        try (Connection con = DaoUtil.getMyConnection()) {
            con.setAutoCommit(false);

            long teamA = 0, teamB = 0;

            try (PreparedStatement ps = con.prepareStatement(fetchSql)) {
                ps.setLong(1, matchId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        teamA = rs.getLong("team_a_id");
                        teamB = rs.getLong("team_b_id");
                    } else {
                        con.rollback();
                        return false;
                    }
                }
            }

            if (tossDecision == null || tossDecision.trim().isEmpty()) {
                con.rollback();
                return false;
            }

            long firstBatting = tossDecision.equalsIgnoreCase("BAT")
                    ? tossWinnerId
                    : (tossWinnerId == teamA ? teamB : teamA);

            try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                ps.setLong(1, tossWinnerId);
                ps.setString(2, tossDecision.toUpperCase());
                ps.setLong(3, firstBatting);
                ps.setLong(4, matchId);

                if (ps.executeUpdate() == 0) {
                    con.rollback();
                    return false;
                }
            }

            con.commit();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public List<Map<String, Object>> liveTournamentCounts() {
        String sql = "SELECT t.tournament_id, t.name, COUNT(m.match_id) AS live_count "
                   + "FROM tournaments t "
                   + "LEFT JOIN matches m ON t.tournament_id = m.tournament_id AND m.status='LIVE' "
                   + "GROUP BY t.tournament_id, t.name ORDER BY t.tournament_id";
        List<Map<String, Object>> list = new ArrayList<>();
        try (PreparedStatement ps = DaoUtil.getMyPreparedStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> map = new HashMap<>();
                map.put("id", rs.getLong("tournament_id"));
                map.put("name", rs.getString("name"));
                map.put("liveCount", rs.getInt("live_count"));
                list.add(map);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Match> getLiveMatchesByTournament(long tournamentId) {
        String sql =
            "SELECT m.match_id, m.tournament_id, m.team_a_id, m.team_b_id, " +
            "       ta.name AS team_a_name, tb.name AS team_b_name, m.datetime, m.venue, " +
            "       m.a_runs, m.a_wkts, m.a_extras, m.a_overs, " +
            "       m.b_runs, m.b_wkts, m.b_extras, m.b_overs, " +
            "       m.first_innings_team_id, m.toss_winner_id, m.toss_decision, m.status " +
            "FROM matches m " +
            "JOIN teams ta ON ta.team_id = m.team_a_id " +
            "JOIN teams tb ON tb.team_id = m.team_b_id " +
            "WHERE m.tournament_id=? AND (m.status='LIVE' OR m.status='MID') " +
            "ORDER BY m.match_id";

        List<Match> list = new ArrayList<>();
        try (PreparedStatement ps = DaoUtil.getMyPreparedStatement(sql)) {
            ps.setLong(1, tournamentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Match m = mapMatch(rs);
                    populateScores(rs, m);
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public Optional<Match> findMatch(long matchId) {
        String sql = "SELECT m.match_id, m.tournament_id, m.team_a_id, m.team_b_id, m.datetime, m.venue, m.status, "
                   + "m.toss_winner_id, m.toss_decision, m.first_innings_team_id, m.winner_team_id, m.result, "
                   + "m.a_runs, m.a_wkts, m.a_extras, m.a_overs, m.b_runs, m.b_wkts, m.b_extras, m.b_overs, "
                   + "ta.name AS team_a_name, tb.name AS team_b_name "
                   + "FROM matches m "
                   + "JOIN teams ta ON ta.team_id = m.team_a_id "
                   + "JOIN teams tb ON tb.team_id = m.team_b_id "
                   + "WHERE m.match_id=?";
        try (PreparedStatement ps = DaoUtil.getMyPreparedStatement(sql)) {
            ps.setLong(1, matchId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Match match = mapMatch(rs);
                    populateScores(rs, match);
                    String status = rs.getString("status");
                    try { match.setStatus(MatchStatus.valueOf(status)); } catch (Exception ignore) {}
                    match.setTossWinnerTeamId(getLong(rs, "toss_winner_id"));
                    String decision = rs.getString("toss_decision");
                    if (decision != null) match.setTossDecision(TossDecision.valueOf(decision));
                    match.setFirstInningsTeamId(getLong(rs, "first_innings_team_id"));
                    match.setWinnerTeamId(getLong(rs, "winner_team_id"));
                    match.setResult(rs.getString("result"));
                    return Optional.of(match);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return Optional.empty();
    }

    @Override
    public boolean lockFirstInnings(long matchId, long battingTeamId, int runs, int wickets, double overs, int extras) {
        String sql = "UPDATE matches SET first_innings_team_id=?, "
                   + "a_runs=?, a_wkts=?, a_overs=?, a_extras=?, status='MID' "
                   + "WHERE match_id=? AND status='LIVE'";
        try (PreparedStatement ps = DaoUtil.getMyPreparedStatement(sql)) {
            ps.setLong(1, battingTeamId);
            ps.setInt(2, runs);
            ps.setInt(3, wickets);
            ps.setDouble(4, overs);
            ps.setInt(5, extras);
            ps.setLong(6, matchId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean lockSecondInnings(long matchId, int runs, int wickets, double overs, int extras) {
        String sql = "UPDATE matches SET b_runs=?, b_wkts=?, b_overs=?, b_extras=?, status='MID' "
                   + "WHERE match_id=? AND status='MID'";
        try (PreparedStatement ps = DaoUtil.getMyPreparedStatement(sql)) {
            ps.setInt(1, runs);
            ps.setInt(2, wickets);
            ps.setDouble(3, overs);
            ps.setInt(4, extras);
            ps.setLong(5, matchId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean endMatch(long matchId) {
        String getSql =
            "SELECT m.tournament_id, m.team_a_id, m.team_b_id, ta.name AS team_a_name, tb.name AS team_b_name, " +
            "m.a_runs, m.a_wkts, m.b_runs, m.b_wkts " +
            "FROM matches m " +
            "JOIN teams ta ON ta.team_id = m.team_a_id " +
            "JOIN teams tb ON tb.team_id = m.team_b_id " +
            "WHERE m.match_id=?";
        String updateSql = "UPDATE matches SET status='FINISHED', winner_team_id=?, result=? WHERE match_id=?";
        String mergePoints =
            "MERGE INTO tournament_points tp " +
            "USING (SELECT ? AS tournament_id, ? AS team_id FROM dual) src " +
            "ON (tp.tournament_id=src.tournament_id AND tp.team_id=src.team_id) " +
            "WHEN MATCHED THEN UPDATE SET played=tp.played+1, won=tp.won+?, lost=tp.lost+?, tied=tp.tied+?, points=tp.points+? " +
            "WHEN NOT MATCHED THEN INSERT (tournament_id, team_id, played, won, lost, tied, points) " +
            "VALUES (?, ?, 1, ?, ?, ?, ?)";

        try (Connection con = DaoUtil.getMyConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(getSql)) {
                ps.setLong(1, matchId);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    long tournamentId = rs.getLong("tournament_id");
                    long teamA = rs.getLong("team_a_id");
                    long teamB = rs.getLong("team_b_id");
                    String teamAName = rs.getString("team_a_name");
                    String teamBName = rs.getString("team_b_name");
                    int aRuns = rs.getInt("a_runs");
                    int bRuns = rs.getInt("b_runs");
                    int aWkts = rs.getInt("a_wkts");
                    int bWkts = rs.getInt("b_wkts");

                    Long winnerId = null;
                    String result;

                    if (aRuns == bRuns) {
                        result = "Match Tied";
                    } else if (aRuns > bRuns) {
                        winnerId = teamA;
                        result = teamAName + " won by " + (aRuns - bRuns) + " runs";
                    } else {
                        winnerId = teamB;
                        result = teamBName + " won by " + (10 - bWkts) + " wickets";
                    }

                    try (PreparedStatement ps2 = con.prepareStatement(updateSql)) {
                        if (winnerId == null)
                            ps2.setNull(1, java.sql.Types.BIGINT);
                        else
                            ps2.setLong(1, winnerId);
                        ps2.setString(2, result);
                        ps2.setLong(3, matchId);
                        ps2.executeUpdate();
                    }

                    int aWon = (winnerId != null && winnerId == teamA) ? 1 : 0;
                    int bWon = (winnerId != null && winnerId == teamB) ? 1 : 0;
                    int tie = (winnerId == null) ? 1 : 0;
                    int aLost = (aWon == 1) ? 0 : (tie == 1 ? 0 : 1);
                    int bLost = (bWon == 1) ? 0 : (tie == 1 ? 0 : 1);
                    int aPts = (aWon == 1) ? 2 : (tie == 1 ? 1 : 0);
                    int bPts = (bWon == 1) ? 2 : (tie == 1 ? 1 : 0);

                    try (PreparedStatement psu = con.prepareStatement(mergePoints)) {
                        psu.setLong(1, tournamentId); psu.setLong(2, teamA);
                        psu.setInt(3, aWon); psu.setInt(4, aLost); psu.setInt(5, tie); psu.setInt(6, aPts);
                        psu.setLong(7, tournamentId); psu.setLong(8, teamA);
                        psu.setInt(9, aWon); psu.setInt(10, aLost); psu.setInt(11, tie); psu.setInt(12, aPts);
                        psu.executeUpdate();

                        psu.setLong(1, tournamentId); psu.setLong(2, teamB);
                        psu.setInt(3, bWon); psu.setInt(4, bLost); psu.setInt(5, tie); psu.setInt(6, bPts);
                        psu.setLong(7, tournamentId); psu.setLong(8, teamB);
                        psu.setInt(9, bWon); psu.setInt(10, bLost); psu.setInt(11, tie); psu.setInt(12, bPts);
                        psu.executeUpdate();
                    }

                    con.commit();
                    return true;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private Match mapMatch(ResultSet rs) throws SQLException {
        Match m = new Match();
        m.setMatchId(rs.getLong("match_id"));
        m.setTournamentId(rs.getLong("tournament_id"));
        m.setTeam1Id(rs.getLong("team_a_id"));
        m.setTeam2Id(rs.getLong("team_b_id"));
        m.setTeam1Name(rs.getString("team_a_name"));
        m.setTeam2Name(rs.getString("team_b_name"));
        Timestamp ts = rs.getTimestamp("datetime");
        if (ts != null) m.setDateTime(ts.toLocalDateTime());
        m.setVenue(rs.getString("venue"));
        return m;
    }

    private void populateScores(ResultSet rs, Match m) throws SQLException {
        m.setARuns(rs.getInt("a_runs"));
        m.setAWkts(rs.getInt("a_wkts"));
        m.setAExtras(rs.getInt("a_extras"));
        m.setAOvers(rs.getDouble("a_overs"));
        m.setBRuns(rs.getInt("b_runs"));
        m.setBWkts(rs.getInt("b_wkts"));
        m.setBExtras(rs.getInt("b_extras"));
        m.setBOvers(rs.getDouble("b_overs"));
        m.setFirstInningsTeamId(getLong(rs, "first_innings_team_id"));
        m.setTossWinnerTeamId(getLong(rs, "toss_winner_id"));
        String decision = rs.getString("toss_decision");
        if (decision != null) m.setTossDecision(TossDecision.valueOf(decision));
    }

    private Long getLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    @Override
    public Optional<Match> startMatch(long matchId) {
        return Optional.empty();
    }

    @Override
    public List<Match> findByTournament(long tournamentId) {
        String sql = "SELECT m.match_id, m.tournament_id, m.team_a_id, m.team_b_id, " +
                     "ta.name AS team_a_name, tb.name AS team_b_name, " +
                     "m.datetime, m.venue, m.status, m.result, " +
                     "m.a_runs, m.a_wkts, m.a_extras, m.a_overs, " +
                     "m.b_runs, m.b_wkts, m.b_extras, m.b_overs, " +
                     "m.first_innings_team_id, m.toss_winner_id, m.toss_decision " +
                     "FROM matches m " +
                     "JOIN teams ta ON ta.team_id = m.team_a_id " +
                     "JOIN teams tb ON tb.team_id = m.team_b_id " +
                     "WHERE m.tournament_id=? " +
                     "ORDER BY m.datetime, m.match_id";

        List<Match> list = new ArrayList<>();
        try (PreparedStatement ps = DaoUtil.getMyPreparedStatement(sql)) {
            ps.setLong(1, tournamentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Match m = new Match();
                    m.setMatchId(rs.getLong("match_id"));
                    m.setTournamentId(rs.getLong("tournament_id"));
                    m.setTeam1Id(rs.getLong("team_a_id"));
                    m.setTeam2Id(rs.getLong("team_b_id"));
                    m.setTeam1Name(rs.getString("team_a_name"));
                    m.setTeam2Name(rs.getString("team_b_name"));
                    Timestamp ts = rs.getTimestamp("datetime");
                    if (ts != null) m.setDateTime(ts.toLocalDateTime());
                    m.setVenue(rs.getString("venue"));
                    m.setResult(rs.getString("result"));
                    String status = rs.getString("status");
                    if (status != null) {
                        try { m.setStatus(MatchStatus.valueOf(status)); } catch (Exception ignore) {}
                    }
                    m.setARuns(rs.getInt("a_runs"));
                    m.setAWkts(rs.getInt("a_wkts"));
                    m.setAExtras(rs.getInt("a_extras"));
                    m.setAOvers(rs.getDouble("a_overs"));
                    m.setBRuns(rs.getInt("b_runs"));
                    m.setBWkts(rs.getInt("b_wkts"));
                    m.setBExtras(rs.getInt("b_extras"));
                    m.setBOvers(rs.getDouble("b_overs"));
                    m.setFirstInningsTeamId(rs.getLong("first_innings_team_id"));
                    m.setTossWinnerTeamId(rs.getLong("toss_winner_id"));
                    String decision = rs.getString("toss_decision");
                    if (decision != null) m.setTossDecision(TossDecision.valueOf(decision));
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
    
    private static final String SQL_UPDATE_STATUS =
            "UPDATE matches SET status = ? WHERE match_id = ?";

    private static final String SQL_LIST_BY_TOURNAMENT_AND_STATUS =
            "SELECT match_id, tournament_id, team_a_id, team_b_id, datetime, status, winner_team_id, venue "
          + "FROM matches WHERE tournament_id = ? AND status = ? ORDER BY datetime, match_id";

    private static final String SQL_COUNT_BY_TOURNAMENT_AND_STATUS =
            "SELECT COUNT(1) FROM matches WHERE tournament_id = ? AND status = ?";

    @Override
    public void updateStatus(long matchId, MatchStatus status) {
        try (Connection con = DaoUtil.getMyConnection();
             PreparedStatement ps = con.prepareStatement(SQL_UPDATE_STATUS)) {
            ps.setString(1, status.name());
            ps.setLong(2, matchId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("updateStatus failed: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Match> findByTournamentAndStatus(long tournamentId, MatchStatus status) {
        List<Match> list = new ArrayList<>();
        try (Connection con = DaoUtil.getMyConnection();
             PreparedStatement ps = con.prepareStatement(SQL_LIST_BY_TOURNAMENT_AND_STATUS)) {
            ps.setLong(1, tournamentId);
            ps.setString(2, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("datetime");
                    Match m = new Match(
                            rs.getLong("match_id"),
                            rs.getLong("tournament_id"),
                            rs.getLong("team_a_id"),
                            rs.getLong("team_b_id"),
                            ts != null ? ts.toLocalDateTime() : null,
                            rs.getString("venue"),
                            MatchStatus.valueOf(rs.getString("status"))
                    );
                    try {
                        long winner = rs.getLong("winner_team_id");
                        if (!rs.wasNull()) {
                            m.setWinnerTeamId(winner);
                        }
                    } catch (SQLException ignore) {}
                    list.add(m);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("findByTournamentAndStatus failed: " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public int countByTournamentAndStatus(long tournamentId, MatchStatus status) {
        try (Connection con = DaoUtil.getMyConnection();
             PreparedStatement ps = con.prepareStatement(SQL_COUNT_BY_TOURNAMENT_AND_STATUS)) {
            ps.setLong(1, tournamentId);
            ps.setString(2, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("countByTournamentAndStatus failed: " + e.getMessage(), e);
        }
    }

}
