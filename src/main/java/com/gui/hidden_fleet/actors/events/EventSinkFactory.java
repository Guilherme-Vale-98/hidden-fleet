package com.gui.hidden_fleet.actors.events;

import com.gui.hidden_fleet.domain.GameId;

@FunctionalInterface
public interface EventSinkFactory {
    EventSink create(GameId gameId);
}
