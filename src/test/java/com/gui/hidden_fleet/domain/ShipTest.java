package com.gui.hidden_fleet.domain;


import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class ShipTest {

    @Test
    void horizontalShipOccupiesConsecutiveColumns() {
        Ship ship = new Ship(ShipType.CRUISER, Coordinate.parse("B2"), Orientation.HORIZONTAL);
        assertThat(ship.cells()).containsExactlyInAnyOrder(
                Coordinate.parse("B2"), Coordinate.parse("C2"), Coordinate.parse("D2"));
    }

    @Test
    void verticalShipOccupiesConsecutiveRows() {
        Ship ship = new Ship(ShipType.DESTROYER, Coordinate.parse("A1"), Orientation.VERTICAL);
        assertThat(ship.cells()).containsExactlyInAnyOrder(
                Coordinate.parse("A1"), Coordinate.parse("A2"));
    }

    @Test
    void shipRunningOffBoardIsRejected() {
        assertThatThrownBy(() ->
                new Ship(ShipType.CARRIER, Coordinate.parse("H1"), Orientation.HORIZONTAL))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void registerHitReturnsFalseForCellNotOnShip() {
        Ship ship = new Ship(ShipType.DESTROYER, Coordinate.parse("A1"), Orientation.VERTICAL);
        assertThat(ship.registerHit(Coordinate.parse("J10"))).isFalse();
        assertThat(ship.isSunk()).isFalse();
    }

    @Test
    void shipSinksWhenAllCellsHit() {
        Ship ship = new Ship(ShipType.DESTROYER, Coordinate.parse("A1"), Orientation.VERTICAL);
        assertThat(ship.registerHit(Coordinate.parse("A1"))).isTrue();
        assertThat(ship.isSunk()).isFalse();
        assertThat(ship.registerHit(Coordinate.parse("A2"))).isTrue();
        assertThat(ship.isSunk()).isTrue();
    }
}