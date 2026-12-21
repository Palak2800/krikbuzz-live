package com.krikbuzz.service;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.BallResult;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.MatchStatus;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.entity.Player;
import com.krikbuzz.repository.PlayerRepository;

import java.util.List;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class MatchSimulatorService {

    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final PlayerRepository playerRepository;

    private final Random random = new Random();

    private final BallResult[] outcomes = {

            BallResult.DOT,
            BallResult.DOT,
            BallResult.DOT,
            BallResult.DOT,

            BallResult.SINGLE,
            BallResult.SINGLE,
            BallResult.SINGLE,
            BallResult.SINGLE,
            BallResult.SINGLE,

            BallResult.TWO,
            BallResult.TWO,

            BallResult.THREE,

            BallResult.FOUR,
            BallResult.FOUR,

            BallResult.SIX,

            BallResult.WICKET,

            BallResult.WIDE,

            BallResult.NO_BALL
    };

    @Transactional
    public Ball simulateBall(String matchId) {

        // Scheduler and admin requests must read the score under the same row lock.
        Match match = matchRepository.findForUpdate(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found"));

        if (match.getStatus() != MatchStatus.LIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Match is not live");
        }

        // Keep the final score visible until the next scheduled delivery.
        if (isInningsComplete(match)) {
            if (match.getInnings() == 1) {
                startSecondInnings(match);
            } else {
                declareResult(match);
                restartMatch(match);
            }
        }

        // Generate random delivery
        BallResult result =
                outcomes[random.nextInt(outcomes.length)];

        // Calculate current over and ball number
        int overNumber = match.getLegalBalls() / 6 + 1;
        int ballNumber = match.getLegalBalls() % 6 + 1;

        // Increase sequence number
        long nextSeq = match.getLastSeq() + 1;

        match.setLastSeq(nextSeq);

        // Update runs
        match.setTotalRuns(
                match.getTotalRuns() + result.getRuns()
        );

        // Update wickets
        if (result == BallResult.WICKET) {

            match.setWickets(
                    match.getWickets() + 1
            );
        }

        // Count only legal deliveries
        if (result.isLegalBall()) {

            match.setLegalBalls(
                    match.getLegalBalls() + 1
            );
        }

        // Create ball record
        Ball ball = new Ball();

        ball.setMatchId(match.getId());
        ball.setSeq(nextSeq);
        ball.setMatchCycle(match.getMatchCycle());

        ball.setInnings(match.getInnings());
        ball.setOverNumber(overNumber);
        ball.setBallNumber(ballNumber);

        ball.setBatsmanId(match.getStrikerId());
        ball.setBowlerId(match.getBowlerId());

        ball.setResult(result);
        ball.setRuns(result.getRuns());
        ball.setLegalBall(result.isLegalBall());
        ball.setWicket(result == BallResult.WICKET);

        ball.setTotalRuns(match.getTotalRuns());
        ball.setTotalWickets(match.getWickets());
        ball.setTotalLegalBalls(match.getLegalBalls());

        // Record who faced this delivery before selecting the next striker.
        if (!isInningsComplete(match)) {
            if (result == BallResult.WICKET) {
                handleWicket(match);
            } else if (result == BallResult.SINGLE || result == BallResult.THREE) {
                rotateStrike(match);
            }
            if (result.isLegalBall() && match.getLegalBalls() % 6 == 0) {
                rotateStrike(match);
                changeBowler(match);
            }
        }

        ballRepository.save(ball);
        matchRepository.save(match);

        log.info(
                "Match: {} | Seq: {} | Result: {} | Score: {}/{}",
                match.getId(),
                nextSeq,
                result,
                match.getTotalRuns(),
                match.getWickets()
        );
        return ball;
    }

    private boolean isInningsComplete(Match match) {
        return match.getWickets() >= 10
                || match.getLegalBalls() >= match.getMaxOvers() * 6
                || (match.getInnings() == 2 && match.getTarget() != null
                    && match.getTotalRuns() >= match.getTarget());
    }

    private void startSecondInnings(Match match) {
        match.setTarget(match.getTotalRuns() + 1);
        match.setInnings(2);
        resetInningsScore(match);
        initializePlayers(match, match.getTeamB(), match.getTeamA());
        log.info("{} chasing a target of {}", match.getTeamB(), match.getTarget());
    }

    private void restartMatch(Match match) {
        match.setMatchCycle(match.getMatchCycle() + 1);
        match.setInnings(1);
        match.setTarget(null);
        resetInningsScore(match);
        initializePlayers(match, match.getTeamA(), match.getTeamB());
        log.info("Started match cycle {}", match.getMatchCycle());
    }

    private void resetInningsScore(Match match) {
        // lastSeq belongs to the entire stream, including previous cycles.
        match.setTotalRuns(0);
        match.setWickets(0);
        match.setLegalBalls(0);
    }

    private void initializePlayers(Match match, String battingTeam, String bowlingTeam) {
        match.setStrikerId(playerRepository.findByTeamAndBattingOrder(battingTeam, 1)
                .orElseThrow().getId());
        match.setNonStrikerId(playerRepository.findByTeamAndBattingOrder(battingTeam, 2)
                .orElseThrow().getId());
        List<Player> bowlers = playerRepository.findByTeamAndCanBowlTrue(bowlingTeam);
        if (bowlers.isEmpty()) {
            throw new IllegalStateException("No bowler for " + bowlingTeam);
        }
        match.setBowlerId(bowlers.get(random.nextInt(bowlers.size())).getId());
    }

    private void declareResult(Match match) {
        int margin = match.getTarget() - 1 - match.getTotalRuns();
        String result;
        if (margin < 0) {
            result = match.getTeamB() + " won by " + (10 - match.getWickets()) + " wickets";
        } else if (margin == 0) {
            result = "Match tied";
        } else {
            result = match.getTeamA() + " won by " + margin + " runs";
        }
        log.info("Match cycle {}: {}", match.getMatchCycle(), result);
    }

    private void rotateStrike(Match match) {

        Long currentStriker = match.getStrikerId();

        match.setStrikerId(match.getNonStrikerId());

        match.setNonStrikerId(currentStriker);
    }

    private void handleWicket(Match match) {

        if (match.getWickets() >= 10) {
            return;
        }

        String battingTeam = match.getInnings() == 1
                ? match.getTeamA()
                : match.getTeamB();

        int nextBattingOrder = match.getWickets() + 2;

        Player nextBatsman = playerRepository
                .findByTeamAndBattingOrder(
                        battingTeam,
                        nextBattingOrder
                )
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Next batsman not found"
                        )
                );

        match.setStrikerId(nextBatsman.getId());

        log.info("New batsman: {}", nextBatsman.getName());
    }

    private void changeBowler(Match match) {

        String bowlingTeam = match.getInnings() == 1
                ? match.getTeamB()
                : match.getTeamA();

        List<Player> bowlers = playerRepository
                .findByTeamAndCanBowlTrue(bowlingTeam);

        List<Player> availableBowlers = bowlers.stream()
                .filter(player ->
                        !player.getId().equals(match.getBowlerId())
                )
                .toList();

        if (availableBowlers.isEmpty()) {
            throw new IllegalStateException(
                    "No alternative bowler available"
            );
        }

        Player nextBowler = availableBowlers.get(
                random.nextInt(availableBowlers.size())
        );

        match.setBowlerId(nextBowler.getId());

        log.info("New bowler: {}", nextBowler.getName());
    }
}
