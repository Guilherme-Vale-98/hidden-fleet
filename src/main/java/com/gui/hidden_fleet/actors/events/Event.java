package com.gui.hidden_fleet.actors.events;

import com.gui.hidden_fleet.domain.PlayerId;

public sealed interface Event permits ErrorEvent, GameOver, GameStarted,
        PlacementAccepted, PlacementRejected,OpponentJoined,ShotResolved  {
        PlayerId recipient();
}
