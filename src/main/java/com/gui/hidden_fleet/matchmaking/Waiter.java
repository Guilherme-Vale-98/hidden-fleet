package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;

import java.util.concurrent.atomic.AtomicBoolean;

public record Waiter(PlayerId waiter, GameId gameId, AtomicBoolean stale) {
}
