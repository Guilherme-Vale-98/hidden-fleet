package com.gui.hidden_fleet.actors.events;

import com.gui.hidden_fleet.domain.Coordinate;
import com.gui.hidden_fleet.domain.PlayerId;
import com.gui.hidden_fleet.domain.ShotResult;

public record ShotResolved(PlayerId recipient, PlayerId shooter,
                           Coordinate target, ShotResult result) implements Event {
}
