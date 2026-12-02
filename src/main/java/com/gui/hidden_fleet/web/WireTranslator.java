package com.gui.hidden_fleet.web;

import com.gui.hidden_fleet.actors.events.*;
import com.gui.hidden_fleet.domain.Coordinate;
import com.gui.hidden_fleet.domain.Orientation;
import com.gui.hidden_fleet.domain.ShipPlacement;
import com.gui.hidden_fleet.domain.ShipType;
import com.gui.hidden_fleet.web.dto.*;

import java.util.List;

public class WireTranslator {

    public Coordinate toCoordinate(FirePayload payload) {
        return Coordinate.parse(payload.coordinate());
    }

    public List<ShipPlacement> toPlacements(PlacePayload payload) {
        return payload.placements().stream()
                .map(this::toPlacement)
                .toList();
    }

    private ShipPlacement toPlacement(PlacementDto dto) {
        return new ShipPlacement(
                ShipType.valueOf(dto.ship()),
                Coordinate.parse(dto.origin()),
                Orientation.valueOf(dto.orientation()));
    }
    public Envelope toEnvelope(Event event) {
        return switch (event) {
            case OpponentJoined e -> new Envelope("opponentJoined", null);
            case PlacementAccepted e -> new Envelope("placementAccepted", null);
            case PlacementRejected e -> new Envelope("placementRejected", new ErrorDto(e.reason()));
            case GameStarted e -> new Envelope("gameStarted", new GameStartedDto(e.yourTurn()));
            case ShotResolved e -> new Envelope("shotResolved", toShotResolvedDto(e));
            case GameOver e -> new Envelope("gameOver", new GameOverDto(e.youWon()));
            case ErrorEvent e -> new Envelope("error", new ErrorDto(e.reason()));
        };
    }
    private ShotResolvedDto toShotResolvedDto(ShotResolved event) {
        ShipType sunk = event.result().sunkShip();
        return new ShotResolvedDto(
                event.recipient().equals(event.shooter()),
                event.target().toString(),
                event.result().outcome().name(),
                sunk == null ? null : sunk.name());
    }

}
