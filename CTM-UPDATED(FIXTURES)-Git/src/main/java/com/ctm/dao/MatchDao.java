package com.ctm.dao;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.ctm.model.Match;
import com.ctm.model.MatchStatus;

public interface MatchDao {
    Map<Long, Integer> todayScheduledCountMap();
    List<Map<String, Object>> getTodayMatches(long tournamentId);
    Optional<Match> startMatch(long matchId);

    List<Map<String, Object>> liveTournamentCounts();
    List<Match> getLiveMatchesByTournament(long tournamentId);
    Optional<Match> findMatch(long matchId);

    boolean lockFirstInnings(long matchId, long battingTeamId, int runs, int wickets, double overs, int extras);
    boolean lockSecondInnings(long matchId, int runs, int wickets, double overs, int extras);
	boolean startMatch(long matchId, long tossWinnerId, String tossDecision);
	boolean endMatch(long matchId);
	List<Match> findByTournament(long tournamentId);
	void updateStatus(long matchId, MatchStatus status);

    List<Match> findByTournamentAndStatus(long tournamentId, MatchStatus status);

    int countByTournamentAndStatus(long tournamentId, MatchStatus status);


}
