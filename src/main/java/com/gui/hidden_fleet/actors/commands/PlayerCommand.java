package com.gui.hidden_fleet.actors.commands;

import com.gui.hidden_fleet.domain.PlayerId;

public sealed interface PlayerCommand extends Command
        permits JoinCommand, PlacementCommand, FireCommand {
    PlayerId playerId();
}
