package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.domain.GameId;

public record  Paired(GameId gameId) implements QuickMatchResult {
}
