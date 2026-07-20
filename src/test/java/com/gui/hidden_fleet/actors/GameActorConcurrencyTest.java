package com.gui.hidden_fleet.actors;

import com.gui.hidden_fleet.actors.commands.Command;
import com.gui.hidden_fleet.actors.commands.FireCommand;
import com.gui.hidden_fleet.actors.commands.JoinCommand;
import com.gui.hidden_fleet.actors.commands.PlacementCommand;
import com.gui.hidden_fleet.actors.events.ErrorEvent;
import com.gui.hidden_fleet.actors.events.Event;
import com.gui.hidden_fleet.actors.events.GameOver;
import com.gui.hidden_fleet.actors.events.GameStarted;
import com.gui.hidden_fleet.actors.events.OpponentJoined;
import com.gui.hidden_fleet.actors.events.PlacementAccepted;
import com.gui.hidden_fleet.actors.events.PlacementRejected;
import com.gui.hidden_fleet.actors.events.ShotResolved;
import com.gui.hidden_fleet.domain.*;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class GameActorConcurrencyTest {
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
        assertEquals(Game.State.IN_PROGRESS, game.state());
        return game;
    }

    static List<Coordinate> fleetCells() {
        List<Coordinate> cells = new ArrayList<>();
        for (int c = 0; c <= 4; c++) cells.add(new Coordinate(c, 0));
        for (int c = 0; c <= 3; c++) cells.add(new Coordinate(c, 2));
        for (int c = 0; c <= 2; c++) cells.add(new Coordinate(c, 4));
        for (int c = 0; c <= 2; c++) cells.add(new Coordinate(c, 6));
        for (int c = 0; c <= 1; c++) cells.add(new Coordinate(c, 8));
        return cells;
    }

    static List<Coordinate> emptyCells(int count) {
        List<Coordinate> cells = new ArrayList<>();
        for (int row : new int[]{9, 7, 5, 3, 1}) {
            for (int col = 0; col <= 9; col++) {
                cells.add(new Coordinate(col, row));
                if (cells.size() == count) return cells;
            }
        }
        return cells;
    }

    static <T extends Event> List<T> eventsOf(List<Event> events, Class<T> type) {
        return events.stream().filter(type::isInstance).map(type::cast).toList();
    }

    @Test
    void actorDrivesFullGame() throws InterruptedException {
        Game game = new Game(GameId.random(), ALICE);
        RecordingEventSink sink = new RecordingEventSink();
        GameActor gameActor = new GameActor(game, sink);
        gameActor.start();

        gameActor.send(new JoinCommand(BOB));
        gameActor.send(new PlacementCommand(ALICE, fleet()));
        gameActor.send(new PlacementCommand(BOB, fleet()));

        List<Coordinate> bobShipCells = fleetCells();
        List<Coordinate> aliceMisses = emptyCells(bobShipCells.size() - 1);
        for (int k = 0; k < bobShipCells.size(); k++) {
            gameActor.send(new FireCommand(ALICE, bobShipCells.get(k)));
            if (k < bobShipCells.size() - 1) {
                gameActor.send(new FireCommand(BOB, aliceMisses.get(k)));
            }
        }

        gameActor.stop();
        assertTrue(gameActor.awaitTermination(Duration.ofSeconds(2)));

        List<Event> events = sink.events();

        assertEquals(Game.State.FINISHED, game.state());
        assertEquals(ALICE, game.winner());
        assertEquals(bobShipCells.size() + aliceMisses.size(), game.history().size());

        assertEquals(1, eventsOf(events, OpponentJoined.class).size());
        assertEquals(2, eventsOf(events, PlacementAccepted.class).size());
        assertEquals(0, eventsOf(events, PlacementRejected.class).size());
        assertEquals(0, eventsOf(events, ErrorEvent.class).size());

        List<GameStarted> started = eventsOf(events, GameStarted.class);
        assertEquals(2, started.size());
        assertTrue(started.stream().anyMatch(e -> e.recipient().equals(ALICE) && e.yourTurn()));
        assertTrue(started.stream().anyMatch(e -> e.recipient().equals(BOB) && !e.yourTurn()));

        List<ShotResolved> aliceShots = eventsOf(events, ShotResolved.class).stream()
                .filter(e -> e.recipient().equals(ALICE)).toList();
        List<ShotResolved> bobShots = eventsOf(events, ShotResolved.class).stream()
                .filter(e -> e.recipient().equals(BOB)).toList();
        assertEquals(game.history().size(), aliceShots.size());
        assertEquals(game.history().size(), bobShots.size());

        List<GameOver> over = eventsOf(events, GameOver.class);
        assertEquals(2, over.size());
        assertTrue(over.stream().anyMatch(e -> e.recipient().equals(ALICE) && e.youWon()));
        assertTrue(over.stream().anyMatch(e -> e.recipient().equals(BOB) && !e.youWon()));
    }
    @Test
    void concurrentFiresAreSerialized() throws InterruptedException{
        Game game = startedGame();
        RecordingEventSink sink = new RecordingEventSink();

        GameActor gameActor = new GameActor(game, sink);
        gameActor.start();
        CountDownLatch startGate = new CountDownLatch(1);
        int threadCount = 50;
        int shotsPerThread = 100;
        Queue<Throwable> failures  = new ConcurrentLinkedQueue<>();
        List<Thread> producers = new ArrayList<>();

        for(int t = 0; t < threadCount ; t++){
            final int threadIndex = t;

            Thread producer = new Thread(() -> {
                try {
                    startGate.await();
                    for(int i = 0; i < shotsPerThread; i++){
                        PlayerId player = (i % 2) == 0 ? ALICE : BOB;
                        int col = (i % 10) ;
                        int row = (threadIndex % 10) ;
                        Command fireCmd = new FireCommand(player, new Coordinate(col,row));
                        gameActor.send(fireCmd);
                    }

                }catch (Throwable ex){
                    failures.add(ex);
                }
            });
            producer.start();
            producers.add(producer);
        }
        startGate.countDown();
        for(Thread p : producers){
            p.join();
        }


        gameActor.stop();
        boolean terminated = gameActor.awaitTermination(Duration.ofSeconds(5));
        assertTrue(terminated);
        List<Event> events = sink.events();
        List<Event> aliceShotResolveds = events.stream().filter(e -> e instanceof ShotResolved).filter(e -> e.recipient().equals(ALICE)).toList();
        List<Event> bobShotResolveds = events.stream().filter(e -> e instanceof ShotResolved).filter(e -> e.recipient().equals(BOB)).toList();
        assertTrue(failures.isEmpty());
        assertEquals(aliceShotResolveds.size(), bobShotResolveds.size());
        assertEquals(game.history().size(), aliceShotResolveds.size());
        assertEquals(game.history().size(), bobShotResolveds.size());
    }
}
