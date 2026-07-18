package com.gui.hidden_fleet.actors.commands;

import com.gui.hidden_fleet.domain.PlayerId;

public record JoinCommand(PlayerId playerId) implements PlayerCommand {
}
