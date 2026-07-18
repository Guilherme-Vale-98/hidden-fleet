package com.gui.hidden_fleet.actors.events;

import com.gui.hidden_fleet.domain.PlayerId;

public record GameOver(PlayerId recipient, boolean youWon) implements Event {
}
