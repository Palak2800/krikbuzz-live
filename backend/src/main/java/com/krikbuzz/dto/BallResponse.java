package com.krikbuzz.dto;

import com.krikbuzz.entity.BallResult;
import java.time.LocalDateTime;

public record BallResponse(
        String type, String matchId, long seq, long matchCycle, int innings,
        int overNumber, int ballNumber, String batsman, String bowler,
        BallResult result, int runs, boolean legalBall, boolean wicket,
        int totalRuns, int totalWickets, int totalLegalBalls,
        String commentary, LocalDateTime createdAt
) {}
