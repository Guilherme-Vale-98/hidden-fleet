package com.gui.hidden_fleet.web;

import com.gui.hidden_fleet.actors.events.*;
import com.gui.hidden_fleet.domain.*;
import com.gui.hidden_fleet.web.dto.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WireTranslatorTest {
    private final PlayerId alice = PlayerId.of("alice");
    private final PlayerId bob = PlayerId.of("bob");
    private final WireTranslator translator = new WireTranslator();

    @Test
    void toCoordinateParsesAlgebraicNotation() {
        Coordinate coordinate = translator.toCoordinate(new FirePayload("C4"));
        assertEquals(new Coordinate(2, 3), coordinate);
    }

    @Test
    void toCoordinateRejectsAnOutOfBoundsCell() {
        assertThrows(IllegalArgumentException.class,
                () -> translator.toCoordinate(new FirePayload("Z9")));
    }

    @Test
    void toPlacementsMapsEveryDtoToDomain() {
        PlacePayload payload = new PlacePayload(List.of(
                new PlacementDto("CARRIER", "A1", "HORIZONTAL"),
                new PlacementDto("DESTROYER", "B3", "VERTICAL")));

        List<ShipPlacement> placements = translator.toPlacements(payload);

        assertEquals(
                List.of(
                        new ShipPlacement(ShipType.CARRIER, new Coordinate(0, 0), Orientation.HORIZONTAL),
                        new ShipPlacement(ShipType.DESTROYER, new Coordinate(1, 2), Orientation.VERTICAL)),
                placements);
    }

    @Test
    void toPlacementsRejectsAnUnknownShipType() {
        PlacePayload payload = new PlacePayload(List.of(
                new PlacementDto("BOAT", "A1", "HORIZONTAL")));

        assertThrows(IllegalArgumentException.class,
                () -> translator.toPlacements(payload));
    }

    @Test
    void shotResolvedForTheTargetIsNotMarkedByYou() {
        ShotResolved event = new ShotResolved(bob, alice, new Coordinate(1, 6), ShotResult.miss());

        Envelope envelope = translator.toEnvelope(event);

        assertEquals(new ShotResolvedDto(false, "B7", "MISS", null), envelope.payload());
    }

    @Test
    void shotResolvedForTheShooterIsMarkedByYouWithAlgebraicTarget() {
        ShotResolved event = new ShotResolved(alice, alice, new Coordinate(1, 6), ShotResult.hit());

        Envelope envelope = translator.toEnvelope(event);

        assertEquals("shotResolved", envelope.type());
        assertEquals(new ShotResolvedDto(true, "B7", "HIT", null), envelope.payload());
    }
    @Test
    void sinkingShotNamesTheSunkShip() {
        ShotResolved event = new ShotResolved(alice, alice, new Coordinate(0, 0),
                ShotResult.hitAndSunk(ShipType.DESTROYER));

        Envelope envelope = translator.toEnvelope(event);

        assertEquals(new ShotResolvedDto(true, "A1", "HIT_AND_SUNK", "DESTROYER"), envelope.payload());
    }

    @Test
    void gameLifecycleEventsMapToTheirTypes() {
        assertEquals(new Envelope("gameStarted", new GameStartedDto(true)),
                translator.toEnvelope(new GameStarted(alice, true)));
        assertEquals(new Envelope("gameOver", new GameOverDto(false)),
                translator.toEnvelope(new GameOver(bob, false)));
    }

    @Test
    void opponentJoinedCarriesNoPayload() {
        Envelope envelope = translator.toEnvelope(new OpponentJoined(alice));

        assertEquals("opponentJoined", envelope.type());
        assertNull(envelope.payload());
    }

    @Test
    void rejectionsAndErrorsCarryTheirReason() {
        assertEquals(new Envelope("placementRejected", new ErrorDto("overlap")),
                translator.toEnvelope(new PlacementRejected(alice, "overlap")));
        assertEquals(new Envelope("error", new ErrorDto("not your turn")),
                translator.toEnvelope(new ErrorEvent(bob, "not your turn")));
    }
}
