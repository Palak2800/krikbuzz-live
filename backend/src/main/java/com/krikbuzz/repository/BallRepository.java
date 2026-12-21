package com.krikbuzz.repository;

import com.krikbuzz.entity.Ball;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BallRepository
        extends JpaRepository<Ball, Long> {

    List<Ball> findByMatchIdAndSeqGreaterThanOrderBySeqAsc(
            String matchId,
            long seq
    );

    Optional<Ball> findByMatchIdAndSeq(String matchId, long seq);

    List<Ball> findByMatchIdAndMatchCycleAndInningsOrderBySeqAsc(
            String matchId,
            long matchCycle,
            int innings
    );

    List<Ball> findByMatchIdAndMatchCycleAndInningsAndOverNumberOrderBySeqAsc(
            String matchId,
            long matchCycle,
            int innings,
            int overNumber
    );
}
