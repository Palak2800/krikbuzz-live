package com.krikbuzz.dto;

import com.krikbuzz.entity.MatchStatus;

public record MatchResponse(
        String id, long sequence, int runs, int wickets, String overs, double runRate,
        int innings, String battingTeam, String bowlingTeam, Integer target,
        long matchCycle, MatchStatus status, String striker, String nonStriker,
        String bowler, String lastBall
) {}
