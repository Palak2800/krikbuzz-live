package com.krikbuzz;

import java.util.Random;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoMatch {
    private final Random random = new Random();
    private final int[] outcomes = {0, 0, 1, 1, 1, 2, 4, 6, -1};
    private int runs, wickets, balls;
    private long sequence;
    private String lastBall = "-";

    @Scheduled(fixedRate = 2500, initialDelay = 2500)
    public synchronized void bowl() {
        // For this prototype, loop one T20 innings.
        if (balls == 120 || wickets == 10) {
            runs = wickets = balls = 0;
        }
        int result = outcomes[random.nextInt(outcomes.length)];
        if (result == -1) {
            wickets++;
            lastBall = "W";
        } else {
            runs += result;
            lastBall = String.valueOf(result);
        }
        balls++;
        sequence++;
    }

    public record Score(String id, long sequence, int runs, int wickets,
                        String overs, String lastBall) {}

    @GetMapping("/api/matches/demo")
    public synchronized Score score() {
        return new Score("demo", sequence, runs, wickets,
                balls / 6 + "." + balls % 6, lastBall);
    }
}
