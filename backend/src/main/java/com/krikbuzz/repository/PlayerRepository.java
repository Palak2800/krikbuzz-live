package com.krikbuzz.repository;

import com.krikbuzz.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository
        extends JpaRepository<Player, Long> {

    List<Player> findByTeamOrderByBattingOrderAsc(
            String team
    );

    List<Player> findByTeamAndCanBowlTrue(
            String team
    );

    Optional<Player> findByTeamAndBattingOrder(
            String team,
            int battingOrder
    );

    boolean existsByTeamAndBattingOrder(
            String team,
            int battingOrder
    );
}