package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.actors.GameActor;
import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;

public record GameHandle(GameId gameId, String code) {
}
