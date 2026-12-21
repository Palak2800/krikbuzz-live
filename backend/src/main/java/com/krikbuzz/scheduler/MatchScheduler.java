package com.krikbuzz.scheduler;

import com.krikbuzz.service.MatchSimulatorService;

import lombok.RequiredArgsConstructor;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MatchScheduler {

    private final MatchSimulatorService matchSimulatorService;

    @Scheduled(fixedRate = 2500, initialDelay = 2500)
    public void generateBall() {

        matchSimulatorService.simulateBall("demo");

    }
}