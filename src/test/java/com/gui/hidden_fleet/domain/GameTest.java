package com.gui.hidden_fleet.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class GameTest {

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

    // Columns F..J are empty in the fleet layout above, so shots there always miss.
    static List<Coordinate> emptyCells() {
        List<Coordinate> cells = new ArrayList<>();
        for (char c = 'F'; c <= 'J'; c++) {
            for (int r = 1; r <= 10; r++) {
                cells.add(Coordinate.parse("" + c + r));
            }
        }
        return cells;
    }

    @Test
    void startsWaitingForOpponent() {
        Game game = new Game(GameId.random(), ALICE);
        assertThat(game.state()).isEqualTo(Game.State.WAITING_FOR_OPPONENT);
    }

    @Test
    void joinMovesToPlacement() {
        Game game = new Game(GameId.random(), ALICE);
        game.join(BOB);
        assertThat(game.state()).isEqualTo(Game.State.PLACING_SHIPS);
    }

    @Test
    void firstPlacementDoesNotStartTheGame() {
        Game game = new Game(GameId.random(), ALICE);
        game.join(BOB);
        game.placeShips(ALICE, fleet());
        assertThat(game.state()).isEqualTo(Game.State.PLACING_SHIPS);
    }

    @Test
    void bothPlacementsStartGameWithPlayerAToMove() {
        Game game = startedGame();
        assertThat(game.state()).isEqualTo(Game.State.IN_PROGRESS);
        assertThat(game.currentTurn()).isEqualTo(ALICE);
    }

    @Test
    void firingOutOfTurnIsRejected() {
        Game game = startedGame();
        assertThatThrownBy(() -> game.fire(BOB, Coordinate.parse("A1")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void firingBeforeGameStartIsRejected() {
        Game game = new Game(GameId.random(), ALICE);
        game.join(BOB);
        assertThatThrownBy(() -> game.fire(ALICE, Coordinate.parse("A1")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void turnFlipsAfterAShot() {
        Game game = startedGame();
        game.fire(ALICE, Coordinate.parse("J1")); // miss on bob's empty column
        assertThat(game.currentTurn()).isEqualTo(BOB);
    }

    @Test
    void firingAfterGameFinishedIsRejected() {
        Game game = playAliceToVictory();
        assertThatThrownBy(() -> game.fire(BOB, Coordinate.parse("J1")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void sinkingEntireFleetFinishesGameAndSetsWinner() {
        Game game = playAliceToVictory();
        assertThat(game.state()).isEqualTo(Game.State.FINISHED);
        assertThat(game.winner()).isEqualTo(ALICE);
    }

    @Test
    void historyRecordsEachShot() {
        Game game = startedGame();
        game.fire(ALICE, Coordinate.parse("A1")); // hits bob's carrier
        assertThat(game.history()).hasSize(1);
        assertThat(game.history().get(0).shooter()).isEqualTo(ALICE);
        assertThat(game.history().get(0).result().outcome()).isEqualTo(ShotResult.Outcome.HIT);
    }

    // Alice fires at every one of bob's 17 occupied cells; bob answers with harmless misses.
    private static Game playAliceToVictory() {
        Game game = startedGame();
        List<Coordinate> aliceTargets = List.of(
                Coordinate.parse("A1"), Coordinate.parse("B1"), Coordinate.parse("C1"),
                Coordinate.parse("D1"), Coordinate.parse("E1"),                 // carrier (5)
                Coordinate.parse("A3"), Coordinate.parse("B3"), Coordinate.parse("C3"),
                Coordinate.parse("D3"),                                          // battleship (4)
                Coordinate.parse("A5"), Coordinate.parse("B5"), Coordinate.parse("C5"), // cruiser (3)
                Coordinate.parse("A7"), Coordinate.parse("B7"), Coordinate.parse("C7"), // submarine (3)
                Coordinate.parse("A9"), Coordinate.parse("B9"));                 // destroyer (2)
        Iterator<Coordinate> bobMisses = emptyCells().iterator();
        for (Coordinate t : aliceTargets) {
            game.fire(ALICE, t);
            if (game.state() == Game.State.FINISHED) {
                break;
            }
            game.fire(BOB, bobMisses.next());
        }
        return game;
    }
}
