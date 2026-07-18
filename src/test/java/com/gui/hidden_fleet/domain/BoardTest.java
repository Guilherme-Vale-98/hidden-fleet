package com.gui.hidden_fleet.domain;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;


class BoardTest {

    static List<ShipPlacement> validFleet() {
        return List.of(
                new ShipPlacement(ShipType.CARRIER,   Coordinate.parse("A1"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.BATTLESHIP, Coordinate.parse("A3"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.CRUISER,    Coordinate.parse("A5"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.SUBMARINE,  Coordinate.parse("A7"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.DESTROYER,  Coordinate.parse("A9"), Orientation.HORIZONTAL));
    }

    @Test
    void acceptsAValidFleet() {
        Board board = new Board();
        assertThat(board.placeFleet(validFleet()).isOk()).isTrue();
        assertThat(board.isFleetPlaced()).isTrue();
    }

    @Test
    void rejectsFleetWithMissingShipType() {
        Board board = new Board();
        List<ShipPlacement> incomplete = validFleet().subList(0, 4);
        assertThat(board.placeFleet(incomplete)).isInstanceOf(Result.Err.class);
    }

    @Test
    void rejectsOverlappingShips() {
        Board board = new Board();
        List<ShipPlacement> overlapping = List.of(
                new ShipPlacement(ShipType.CARRIER,   Coordinate.parse("A1"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.BATTLESHIP, Coordinate.parse("A1"), Orientation.VERTICAL),
                new ShipPlacement(ShipType.CRUISER,    Coordinate.parse("C5"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.SUBMARINE,  Coordinate.parse("C7"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.DESTROYER,  Coordinate.parse("C9"), Orientation.HORIZONTAL));
        assertThat(board.placeFleet(overlapping)).isInstanceOf(Result.Err.class);
    }

    @Test
    void cannotPlaceFleetTwice() {
        Board board = new Board();
        board.placeFleet(validFleet());
        assertThat(board.placeFleet(validFleet())).isInstanceOf(Result.Err.class);
    }

    @Test
    void missReturnsMissOutcome() {
        Board board = new Board();
        board.placeFleet(validFleet());
        assertThat(board.receiveShot(Coordinate.parse("A2")).orElseThrow().outcome())
                .isEqualTo(ShotResult.Outcome.MISS);
    }

    @Test
    void hitReturnsHitThenSinksAndReportsWin() {
        Board board = new Board();
        board.placeFleet(validFleet());
        assertThat(board.receiveShot(Coordinate.parse("A9")).orElseThrow().outcome())
                .isEqualTo(ShotResult.Outcome.HIT);
        ShotResult sunk = board.receiveShot(Coordinate.parse("B9")).orElseThrow();
        assertThat(sunk.outcome()).isEqualTo(ShotResult.Outcome.HIT_AND_SUNK);
        assertThat(sunk.sunkShip()).isEqualTo(ShipType.DESTROYER);
    }

    @Test
    void rejectsRepeatShotAtSameCell() {
        Board board = new Board();
        board.placeFleet(validFleet());
        board.receiveShot(Coordinate.parse("A2"));
        assertThat(board.receiveShot(Coordinate.parse("A2"))).isInstanceOf(Result.Err.class);
    }

    @Test
    void receiveShotBeforePlacementIsIllegal() {
        Board board = new Board();
        assertThatThrownBy(() -> board.receiveShot(Coordinate.parse("A1")))
                .isInstanceOf(IllegalStateException.class);
    }
}
