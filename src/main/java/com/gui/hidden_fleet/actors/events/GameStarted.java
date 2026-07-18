package com.gui.hidden_fleet.actors.events;

import com.gui.hidden_fleet.domain.PlayerId;

public record GameStarted(PlayerId recipient, boolean yourTurn) implements Event {
}
