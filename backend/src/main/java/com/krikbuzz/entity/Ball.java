package com.krikbuzz.entity;

import jakarta.persistence.*;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "balls",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"match_id", "seq"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false)
    private String matchId;

    @Column(nullable = false)
    private long seq;

    @Column(nullable = false)
    private long matchCycle;

    @Column(nullable = false)
    private int innings;

    @Column(nullable = false)
    private int overNumber;

    @Column(nullable = false)
    private int ballNumber;

    @Column(nullable = false)
    private Long batsmanId;

    @Column(nullable = false)
    private Long bowlerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BallResult result;

    @Column(nullable = false)
    private int runs;

    @Column(nullable = false)
    private boolean legalBall;

    @Column(nullable = false)
    private boolean wicket;

    @Column(nullable = false)
    private int totalRuns;

    @Column(nullable = false)
    private int totalWickets;

    @Column(nullable = false)
    private int totalLegalBalls;

    @Column(length = 1000)
    private String commentary;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}