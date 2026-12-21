package com.krikbuzz;

import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PlayerRepository;
import com.krikbuzz.scheduler.MatchScheduler;
import com.krikbuzz.service.MatchSimulatorService;
import com.krikbuzz.service.MatchService;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import java.util.concurrent.*;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:simulator;MODE=PostgreSQL",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "jwt.secret=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "admin.email=", "admin.password="
})
@AutoConfigureMockMvc
@Transactional
class MatchSimulatorTest {
    @MockitoBean MatchScheduler scheduler;
    @Autowired MatchSimulatorService simulator;
    @Autowired MatchRepository matches;
    @Autowired BallRepository balls;
    @Autowired PlayerRepository players;
    @Autowired MatchService scoreboard;
    @Autowired MockMvc mvc;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentDeliveriesUseDifferentSequences() throws Exception {
        // Separate transactions, like a scheduler tick and a simultaneous POST.
        Match match = matches.findById("demo").orElseThrow();
        match.setId("concurrent");
        matches.saveAndFlush(match);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var start = new CyclicBarrier(2);
            Callable<Long> generate = () -> {
                start.await(5, TimeUnit.SECONDS);
                return simulator.simulateBall("concurrent").getSeq();
            };
            var first = pool.submit(generate);
            var second = pool.submit(generate);
            assertEquals(Set.of(1L, 2L), Set.of(first.get(10, TimeUnit.SECONDS),
                    second.get(10, TimeUnit.SECONDS)));
            assertEquals(2, matches.findById("concurrent").orElseThrow().getLastSeq());
        } finally {
            balls.deleteAll(balls.findByMatchIdAndSeqGreaterThanOrderBySeqAsc("concurrent", 0));
            matches.deleteById("concurrent");
        }
    }

    @Test
    void publicScoreAndHistoryRespectSequence() throws Exception {
        for (int i = 0; i < 3; i++) simulator.simulateBall("demo");
        mvc.perform(get("/api/matches")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("demo"));
        mvc.perform(get("/api/matches/demo")).andExpect(status().isOk())
                .andExpect(jsonPath("$.sequence").value(3))
                .andExpect(jsonPath("$.striker").isNotEmpty())
                .andExpect(jsonPath("$.bowler").isNotEmpty());
        String path = "/api/matches/demo/balls";
        mvc.perform(get(path)).andExpect(jsonPath("$.balls.length()").value(3));
        mvc.perform(get(path).param("since", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.balls.length()").value(2))
                .andExpect(jsonPath("$.balls[0].type").value("ball"))
                .andExpect(jsonPath("$.balls[0].seq").value(2))
                .andExpect(jsonPath("$.balls[1].seq").value(3));
        mvc.perform(get(path).param("since", "99")).andExpect(status().isOk())
                .andExpect(jsonPath("$.balls").isEmpty());
    }

    @Test
    void rejectsInvalidSequenceAndUnknownMatches() throws Exception {
        mvc.perform(get("/api/matches/demo/balls?since=-1")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/matches/missing")).andExpect(status().isNotFound());
        mvc.perform(get("/api/matches/missing/balls")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource({"120,5", "91,10"})
    void startsChaseOnNextDelivery(int legalBalls, int wickets) {
        Match match = matches.findById("demo").orElseThrow();
        match.setLegalBalls(legalBalls);
        match.setWickets(wickets);
        match.setTotalRuns(180);
        match.setLastSeq(130);
        simulator.simulateBall("demo");

        Ball first = balls.findByMatchIdAndSeq("demo", 131).orElseThrow();
        assertEquals(2, first.getInnings());
        assertEquals(1, first.getMatchCycle());
        assertEquals(1, first.getOverNumber());
        assertEquals(1, first.getBallNumber());
        assertEquals(first.getRuns(), first.getTotalRuns());
        assertEquals(first.isWicket() ? 1 : 0, first.getTotalWickets());
        assertEquals(first.isLegalBall() ? 1 : 0, first.getTotalLegalBalls());
        assertEquals("Australia", players.findById(first.getBatsmanId()).orElseThrow().getTeam());
        assertEquals("India", players.findById(first.getBowlerId()).orElseThrow().getTeam());
        var score = scoreboard.getMatchById("demo");
        assertEquals(181, score.target());
        assertEquals("Australia", score.battingTeam());
        assertEquals(first.getResult().name(), score.lastBall());
    }

    @ParameterizedTest
    @CsvSource({"181,99,4", "180,120,8", "150,110,10"})
    void restartsAfterWinTieOrLoss(int runs, int legalBalls, int wickets) {
        Match match = matches.findById("demo").orElseThrow();
        match.setInnings(2);
        match.setTarget(181);
        match.setTotalRuns(runs);
        match.setLegalBalls(legalBalls);
        match.setWickets(wickets);
        match.setLastSeq(250);
        simulator.simulateBall("demo");
        var score = scoreboard.getMatchById("demo");
        assertEquals(251, score.sequence());
        assertEquals(2, score.matchCycle());
        assertEquals(1, score.innings());
        assertNull(score.target());
        assertEquals("India", score.battingTeam());
        Ball first = balls.findByMatchIdAndSeq("demo", 251).orElseThrow();
        assertEquals(2, first.getMatchCycle());
        assertEquals(first.getRuns(), score.runs());
    }

    @Test
    void preservesHistoryAcrossTwoShortInnings() {
        Match match = matches.findById("demo").orElseThrow();
        match.setMaxOvers(1);
        for (int i = 0; i < 60 && match.getMatchCycle() == 1; i++) {
            simulator.simulateBall("demo");
        }
        assertEquals(2, match.getMatchCycle());
        var history = balls.findByMatchIdAndSeqGreaterThanOrderBySeqAsc("demo", 0);
        assertEquals(match.getLastSeq(), history.size());
        for (int i = 0; i < history.size(); i++) {
            assertEquals(i + 1, history.get(i).getSeq());
        }
        assertEquals(1, history.getFirst().getMatchCycle());
        assertEquals(2, history.getLast().getMatchCycle());
    }
}
