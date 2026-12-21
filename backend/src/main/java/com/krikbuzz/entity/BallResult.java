package com.krikbuzz.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BallResult {

    DOT(0, true),
    SINGLE(1, true),
    TWO(2, true),
    THREE(3, true),
    FOUR(4, true),
    SIX(6, true),
    WICKET(0, true),
    WIDE(1, false),
    NO_BALL(1, false);

    private final int runs;
    private final boolean legalBall;
}