package com.krikbuzz.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "players",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"team", "batting_order"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String team;

    @Column(name = "batting_order", nullable = false)
    private int battingOrder;

    @Column(nullable = false)
    private boolean canBowl;

    public Player(String name, String team,
                  int battingOrder, boolean canBowl) {

        this.name = name;
        this.team = team;
        this.battingOrder = battingOrder;
        this.canBowl = canBowl;
    }
}