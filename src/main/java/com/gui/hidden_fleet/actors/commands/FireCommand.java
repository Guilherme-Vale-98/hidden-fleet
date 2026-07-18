package com.gui.hidden_fleet.actors.commands;

import com.gui.hidden_fleet.domain.Coordinate;
import com.gui.hidden_fleet.domain.PlayerId;

public record FireCommand(PlayerId playerId, Coordinate coordinate) implements PlayerCommand {
}
