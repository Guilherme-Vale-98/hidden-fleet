package com.gui.hidden_fleet.actors.commands;

import com.gui.hidden_fleet.domain.PlayerId;
import com.gui.hidden_fleet.domain.ShipPlacement;

import java.util.List;

public record PlacementCommand(PlayerId playerId, List<ShipPlacement> shipPlacements) implements PlayerCommand {
}
