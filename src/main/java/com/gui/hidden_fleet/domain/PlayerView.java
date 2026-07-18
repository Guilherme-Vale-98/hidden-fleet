package com.gui.hidden_fleet.domain;

import java.util.Map;
import java.util.Set;

public record PlayerView(
        GameId gameId,
        Game.State state,
        PlayerId currentTurn,
        PlayerId winner,
        Set<Coordinate> ownShipCells,
        Set<Coordinate> shotsAgainstMe,
        Map<Coordinate, ShotResult.Outcome> myShotsOnEnemy
) {}
