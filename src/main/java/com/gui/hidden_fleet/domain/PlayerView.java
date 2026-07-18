package com.gui.hidden_fleet.domain;

import java.util.Map;
import java.util.Set;

/**
 * What a single player is allowed to see of a game.
 * <p>
 * Deliberately contains no field that could hold the opponent's un-hit ship
 * positions: you get your own ships, the shots the enemy has landed on you, and
 * your own shots on the enemy (each with its outcome) — nothing else.
 */
public record PlayerView(
        GameId gameId,
        Game.State state,
        PlayerId currentTurn,
        PlayerId winner,
        Set<Coordinate> ownShipCells,
        Set<Coordinate> shotsAgainstMe,
        Map<Coordinate, ShotResult.Outcome> myShotsOnEnemy
) {}
