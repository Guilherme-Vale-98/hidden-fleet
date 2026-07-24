package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.domain.GameId;

public record Joined(GameId gameId) implements JoinResult {
}
