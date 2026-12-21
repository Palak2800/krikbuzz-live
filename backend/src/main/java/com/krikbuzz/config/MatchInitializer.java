package com.krikbuzz.config;

import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.MatchStatus;
import com.krikbuzz.entity.Player;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PlayerRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
@Order(2)
public class MatchInitializer implements CommandLineRunner {

    private final MatchRepository matchRepository;
    private final PlayerRepository playerRepository;

    @Override
    @Transactional
    public void run(String... args) {

        if (matchRepository.existsById("demo")) {

            log.info("Demo match already exists");
            return;
        }

        String battingTeam = "India";
        String bowlingTeam = "Australia";

        Player striker = playerRepository
                .findByTeamAndBattingOrder(battingTeam, 1)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Striker not found"
                        )
                );

        Player nonStriker = playerRepository
                .findByTeamAndBattingOrder(battingTeam, 2)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Non-striker not found"
                        )
                );

        Player bowler = playerRepository
                .findByTeamAndBattingOrder(bowlingTeam, 9)
                .filter(Player::isCanBowl)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Opening bowler not found"
                        )
                );

        Match match = new Match();

        match.setId("demo");

        match.setTeamA(battingTeam);
        match.setTeamB(bowlingTeam);

        match.setInnings(1);
        match.setTotalRuns(0);
        match.setWickets(0);
        match.setLegalBalls(0);
        match.setMaxOvers(20);

        match.setLastSeq(0);
        match.setMatchCycle(1);

        match.setStrikerId(striker.getId());
        match.setNonStrikerId(nonStriker.getId());
        match.setBowlerId(bowler.getId());

        match.setStatus(MatchStatus.LIVE);

        matchRepository.save(match);

        log.info("Demo match created successfully");

        log.info("Striker: {}", striker.getName());

        log.info("Non-Striker: {}", nonStriker.getName());

        log.info("Bowler: {}", bowler.getName());
    }
}