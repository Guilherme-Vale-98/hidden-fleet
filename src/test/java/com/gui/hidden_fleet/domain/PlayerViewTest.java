package com.gui.hidden_fleet.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class PlayerViewTest {

    static final PlayerId ALICE = PlayerId.of("alice");
    static final PlayerId BOB = PlayerId.of("bob");

    static List<ShipPlacement> fleet() {
        return List.of(
                new ShipPlacement(ShipType.CARRIER,   Coordinate.parse("A1"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.BATTLESHIP, Coordinate.parse("A3"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.CRUISER,    Coordinate.parse("A5"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.SUBMARINE,  Coordinate.parse("A7"), Orientation.HORIZONTAL),
                new ShipPlacement(ShipType.DESTROYER,  Coordinate.parse("A9"), Orientation.HORIZONTAL));
    }

    static Game startedGame() {
        Game game = new Game(GameId.random(), ALICE);
        game.join(BOB);
        game.placeShips(ALICE, fleet());
        game.placeShips(BOB, fleet());
        return game;
    }

    @Test
    void viewShowsOwnShipsButNoEnemyShotsYet() {
        Game game = startedGame();
        PlayerView aliceView = game.viewFor(ALICE);
        assertThat(aliceView.ownShipCells()).contains(Coordinate.parse("A1"));
        assertThat(aliceView.myShotsOnEnemy()).isEmpty();
        assertThat(aliceView.shotsAgainstMe()).isEmpty();
    }

    @Test
    void viewRecordsMyShotsOnEnemyWithOutcomes() {
        Game game = startedGame();
        game.fire(ALICE, Coordinate.parse("A1")); // hits bob's carrier
        game.fire(BOB, Coordinate.parse("J10"));  // miss on alice
        PlayerView aliceView = game.viewFor(ALICE);
        assertThat(aliceView.myShotsOnEnemy())
                .containsEntry(Coordinate.parse("A1"), ShotResult.Outcome.HIT);
        assertThat(aliceView.shotsAgainstMe()).contains(Coordinate.parse("J10"));
    }

    @Test
    void enemyViewNeverLeaksUnhitShipCells() {
        Game game = startedGame();
        game.fire(ALICE, Coordinate.parse("A1")); // alice hits ONE cell of bob's carrier
        PlayerView aliceView = game.viewFor(ALICE);
        // Alice knows only the single cell she fired at — not the rest of bob's carrier.
        assertThat(aliceView.myShotsOnEnemy().keySet()).containsExactly(Coordinate.parse("A1"));
        // Bob still sees his own ships in full.
        PlayerView bobView = game.viewFor(BOB);
        assertThat(bobView.ownShipCells()).contains(Coordinate.parse("B1"));
    }
}
