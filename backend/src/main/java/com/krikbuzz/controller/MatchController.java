package com.krikbuzz.controller;

import com.krikbuzz.dto.BallResponse;
import com.krikbuzz.dto.MatchResponse;
import com.krikbuzz.service.MatchService;
import com.krikbuzz.service.MatchSimulatorService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/matches")
public class MatchController {
    private final MatchService matchService;
    private final MatchSimulatorService simulator;

    @PostMapping("/{id}/simulate")
    public BallResponse simulate(@PathVariable String id) {
        return matchService.toBallResponse(simulator.simulateBall(id));
    }

    @GetMapping
    public List<MatchResponse> getAllMatches() {
        return matchService.getAllMatches();
    }

    @GetMapping("/{id}")
    public MatchResponse getMatchById(@PathVariable String id) {
        return matchService.getMatchById(id);
    }

    @GetMapping("/{id}/balls")
    public Map<String, List<BallResponse>> getBalls(
            @PathVariable String id, @RequestParam(defaultValue = "0") long since) {
        return Map.of("balls", matchService.getBallsSince(id, since));
    }
}
