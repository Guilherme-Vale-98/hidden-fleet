package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.actors.RecordingEventSink;
import com.gui.hidden_fleet.actors.commands.JoinCommand;
import com.gui.hidden_fleet.actors.events.Event;
import com.gui.hidden_fleet.actors.events.EventSinkFactory;
import com.gui.hidden_fleet.actors.events.OpponentJoined;
import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class MatchManagerTest {

    private static final PlayerId ALICE = PlayerId.of("alice");
    private static final PlayerId BOB = PlayerId.of("bob");

    private final Map<GameId, RecordingEventSink> sinks = new ConcurrentHashMap<>();

    private MatchManager newManager() {
        return new MatchManager(recordingFactory(), new GameCodeGenerator());
    }

    private EventSinkFactory recordingFactory() {
        return gameId -> {
            RecordingEventSink sink = new RecordingEventSink();
            sinks.put(gameId, sink);
            return sink;
        };
    }

    private void awaitEvent(RecordingEventSink sink, Class<? extends Event> type) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
        while (System.nanoTime() < deadline) {
            if (sink.events().stream().anyMatch(type::isInstance)) {
                return;
            }
            Thread.sleep(5);
        }
        fail("Timed out waiting for event: " + type.getSimpleName());
    }

    @Test
    void createThenRouteJoinReachesTheGame() throws InterruptedException {
        MatchManager manager = newManager();

        GameHandle handle = manager.create(ALICE);
        manager.route(handle.gameId(), new JoinCommand(BOB));

        awaitEvent(sinks.get(handle.gameId()), OpponentJoined.class);
    }

    @Test
    void routeToUnknownGameIsSafeNoOp() {
        MatchManager manager = newManager();

        assertDoesNotThrow(() -> manager.route(GameId.random(), new JoinCommand(BOB)));
    }

    @Test
    void disposeMakesFurtherRoutingASafeNoOp() throws InterruptedException {
        MatchManager manager = newManager();
        GameHandle handle = manager.create(ALICE);
        manager.route(handle.gameId(), new JoinCommand(BOB));
        awaitEvent(sinks.get(handle.gameId()), OpponentJoined.class);

        manager.dispose(handle.gameId());

        assertDoesNotThrow(() -> manager.route(handle.gameId(), new JoinCommand(ALICE)));
    }

    @Test
    void concurrentCreatesProduceDistinctCodesAndIds() throws InterruptedException {
        MatchManager manager = newManager();
        int threadCount = 50;
        CountDownLatch startGate = new CountDownLatch(1);
        Queue<GameHandle> handles = new ConcurrentLinkedQueue<>();
        Queue<Throwable> failures = new ConcurrentLinkedQueue<>();
        List<Thread> producers = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            Thread producer = new Thread(() -> {
                try {
                    startGate.await();
                    handles.add(manager.create(ALICE));
                } catch (Throwable ex) {
                    failures.add(ex);
                }
            });
            producer.start();
            producers.add(producer);
        }
        startGate.countDown();
        for (Thread producer : producers) {
            producer.join();
        }

        assertTrue(failures.isEmpty(), "producers threw: " + failures);
        assertEquals(threadCount, handles.size());

        Set<String> codes = handles.stream().map(GameHandle::code).collect(Collectors.toSet());
        Set<GameId> ids = handles.stream().map(GameHandle::gameId).collect(Collectors.toSet());
        assertEquals(threadCount, codes.size(), "duplicate codes were handed out");
        assertEquals(threadCount, ids.size(), "duplicate ids were handed out");

        handles.forEach(h -> manager.dispose(h.gameId()));
    }

    @Test
    void reserveLoopRetriesWhenAGeneratedCodeCollides() {
        Queue<String> scripted = new ConcurrentLinkedQueue<>(List.of("AAAA-AAAA", "AAAA-AAAA", "BBBB-BBBB"));
        GameCodeGenerator collidingGenerator = new GameCodeGenerator() {
            @Override
            public String generate() {
                return scripted.poll();
            }
        };
        MatchManager manager = new MatchManager(recordingFactory(), collidingGenerator);

        GameHandle first = manager.create(ALICE);
        GameHandle second = manager.create(BOB);

        assertEquals("AAAA-AAAA", first.code());
        assertEquals("BBBB-BBBB", second.code());
        assertNotEquals(first.code(), second.code());
    }
}
