package com.gui.hidden_fleet.actors.events;

import com.gui.hidden_fleet.domain.PlayerId;

public record PlacementRejected(PlayerId recipient, String reason) implements Event {
}
