package com.krikbuzz.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
public class Match {

    @Id
    private String id;

    @Column(nullable = false)
    private String teamA;

    @Column(nullable = false)
    private String teamB;

    private int innings = 1;

    private int totalRuns = 0;

    private int wickets = 0;

    private int legalBalls = 0;

    private int maxOvers = 20;

    private Integer target;

    private long lastSeq = 0;

    private long matchCycle = 1;

    private Long strikerId;

    private Long nonStrikerId;

    private Long bowlerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchStatus status = MatchStatus.LIVE;

}