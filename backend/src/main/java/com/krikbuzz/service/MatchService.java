package com.krikbuzz.service;

import com.krikbuzz.dto.BallResponse;
import com.krikbuzz.dto.MatchResponse;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.Player;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchService {
    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final PlayerRepository playerRepository;

    public List<MatchResponse> getAllMatches() {
        Map<Long, String> players = getPlayerNames();
        return matchRepository.findAll().stream()
                .map(match -> buildMatchResponse(match, players))
                .toList();
    }

    public MatchResponse getMatchById(String matchId) {
        return buildMatchResponse(findMatch(matchId), getPlayerNames());
    }

    public List<BallResponse> getBallsSince(String matchId, long since) {
        if (since < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sequence cannot be negative");
        }
        findMatch(matchId);
        List<Ball> balls = ballRepository.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(matchId, since);
        if (balls.isEmpty()) return List.of();

        Map<Long, String> players = getPlayerNames();
        return balls.stream().map(ball -> buildBallResponse(ball, players)).toList();
    }

    private Match findMatch(String matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Match not found"));
    }

    private Map<Long, String> getPlayerNames() {
        return playerRepository.findAll().stream()
                .collect(Collectors.toMap(Player::getId, Player::getName));
    }

    private MatchResponse buildMatchResponse(Match match, Map<Long, String> players) {
        int legalBalls = match.getLegalBalls();
        String overs = legalBalls / 6 + "." + legalBalls % 6;
        double rate = legalBalls == 0 ? 0 : match.getTotalRuns() * 6.0 / legalBalls;
        boolean first = match.getInnings() == 1;
        String lastBall = ballRepository.findByMatchIdAndSeq(match.getId(), match.getLastSeq())
                .map(ball -> ball.getResult().name()).orElse("-");

        return new MatchResponse(
                match.getId(), match.getLastSeq(), match.getTotalRuns(), match.getWickets(),
                overs, Math.round(rate * 100.0) / 100.0, match.getInnings(),
                first ? match.getTeamA() : match.getTeamB(),
                first ? match.getTeamB() : match.getTeamA(),
                match.getTarget(), match.getMatchCycle(), match.getStatus(),
                players.get(match.getStrikerId()), players.get(match.getNonStrikerId()),
                players.get(match.getBowlerId()), lastBall);
    }

    public BallResponse toBallResponse(Ball ball) {
        return buildBallResponse(ball, getPlayerNames());
    }

    private BallResponse buildBallResponse(Ball ball, Map<Long, String> players) {
        return new BallResponse(
                "ball", ball.getMatchId(), ball.getSeq(), ball.getMatchCycle(), ball.getInnings(),
                ball.getOverNumber(), ball.getBallNumber(), players.get(ball.getBatsmanId()),
                players.get(ball.getBowlerId()), ball.getResult(), ball.getRuns(),
                ball.isLegalBall(), ball.isWicket(), ball.getTotalRuns(), ball.getTotalWickets(),
                ball.getTotalLegalBalls(), ball.getCommentary(), ball.getCreatedAt());
    }
}
