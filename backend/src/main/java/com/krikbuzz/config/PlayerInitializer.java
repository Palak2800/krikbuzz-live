package com.krikbuzz.config;

import com.krikbuzz.entity.Player;
import com.krikbuzz.repository.PlayerRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
@Order(1)
public class PlayerInitializer implements CommandLineRunner {

    private final PlayerRepository playerRepository;

    @Override
    @Transactional
    public void run(String... args) {

        List<Player> players = List.of(

                // Team India

                new Player("Rohit Sharma", "India", 1, false),
                new Player("Shubman Gill", "India", 2, false),
                new Player("Virat Kohli", "India", 3, false),
                new Player("Suryakumar Yadav", "India", 4, false),
                new Player("Rishabh Pant", "India", 5, false),
                new Player("Hardik Pandya", "India", 6, true),
                new Player("Ravindra Jadeja", "India", 7, true),
                new Player("Axar Patel", "India", 8, true),
                new Player("Kuldeep Yadav", "India", 9, true),
                new Player("Jasprit Bumrah", "India", 10, true),
                new Player("Mohammed Siraj", "India", 11, true),

                // Team Australia

                new Player("Travis Head", "Australia", 1, false),
                new Player("David Warner", "Australia", 2, false),
                new Player("Steve Smith", "Australia", 3, false),
                new Player("Glenn Maxwell", "Australia", 4, true),
                new Player("Josh Inglis", "Australia", 5, false),
                new Player("Marcus Stoinis", "Australia", 6, true),
                new Player("Mitchell Marsh", "Australia", 7, true),
                new Player("Pat Cummins", "Australia", 8, true),
                new Player("Mitchell Starc", "Australia", 9, true),
                new Player("Adam Zampa", "Australia", 10, true),
                new Player("Josh Hazlewood", "Australia", 11, true)
        );

        int added = 0;

        for (Player player : players) {

            boolean exists =
                    playerRepository.existsByTeamAndBattingOrder(
                            player.getTeam(),
                            player.getBattingOrder()
                    );

            if (!exists) {
                playerRepository.save(player);
                added++;
            }
        }

        log.info("Players initialized. New players added: {}", added);
    }
}