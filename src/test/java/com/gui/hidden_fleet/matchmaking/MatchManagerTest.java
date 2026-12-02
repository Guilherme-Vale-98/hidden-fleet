package com.gui.hidden_fleet.matchmaking;

import com.gui.hidden_fleet.actors.RecordingEventSink;
import com.gui.hidden_fleet.actors.commands.JoinCommand;
import com.gui.hidden_fleet.actors.events.Event;
import com.gui.hidden_fleet.actors.events.EventSinkFactory;
import com.gui.hidden_fleet.actors.events.OpponentJoined;
import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;
import org.hibernate.mapping.Join;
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
import java.util.function.IntFunction;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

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


    private <T> List<T> runConcurrently(int count, IntFunction<T> action) throws InterruptedException {
        CountDownLatch startGate = new CountDownLatch(1);
        Queue<T> results = new ConcurrentLinkedQueue<>();
        Queue<Throwable> failures = new ConcurrentLinkedQueue<>();
        List<Thread> threads = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            int index = i;
            Thread thread = new Thread(() -> {
                try {
                    startGate.await();
                    results.add(action.apply(index));
                } catch (Throwable ex) {
                    failures.add(ex);
                }
            });
            thread.start();
            threads.add(thread);
        }
        startGate.countDown();
        for (Thread thread : threads) {
            thread.join();
        }

        assertTrue(failures.isEmpty(), "a producer thread threw: " + failures);
        return List.copyOf(results);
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
        List<GameHandle> handles = runConcurrently(threadCount, i -> manager.create(ALICE));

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


    @Test
    void whenPlayerJoinsAMatchTheGameAddsPlayerB() throws InterruptedException {
        MatchManager matchManager = newManager();
        GameHandle gameHandle = matchManager.create(ALICE);
        JoinResult result = matchManager.join(BOB, gameHandle.code());
        assertInstanceOf(Joined.class, result);
        awaitEvent(sinks.get(gameHandle.gameId()), OpponentJoined.class);
    }


    @Test
    void whenPlayerJoinsAMatchThatDoesntExistReturnNotFound(){
        MatchManager matchManager = newManager();
        JoinResult result = matchManager.join(BOB, "oikjo");
        assertInstanceOf(NotFound.class, result);
    }

    @Test
    void whenPlayerJoinsABusyMatchReturnNotJoinable(){
        MatchManager matchManager = newManager();
        GameHandle gameHandle = matchManager.create(ALICE);
        matchManager.join(BOB, gameHandle.code());

        JoinResult result = matchManager.join(BOB, gameHandle.code());
        assertInstanceOf(NotJoinable.class, result);

    }

    @Test
    void whenPlayerSelfJoinsReturnSelfJoin(){
        MatchManager matchManager = newManager();
        GameHandle gameHandle = matchManager.create(ALICE);
        JoinResult result = matchManager.join(ALICE, gameHandle.code());
        assertInstanceOf(SelfJoin.class, result);

    }

    @Test
    void concurrentJoinsOnSameCodeAdmitExactlyOne() throws InterruptedException {
        MatchManager matchManager = newManager();
        GameHandle gameHandle = matchManager.create(ALICE);
        String code = gameHandle.code();

        int joinerCount = 50;
        List<JoinResult> results =
                runConcurrently(joinerCount, i -> matchManager.join(PlayerId.of("p"+ i), code));

        long joined = results.stream().filter(r -> r instanceof Joined).count();
        long notJoinable = results.stream().filter(r -> r instanceof NotJoinable).count();
        assertEquals(1, joined, "exactly one joiner should be admitted");
        assertEquals(joinerCount - 1, notJoinable, "every other joiner should be turned away");
    }

    @Test
    void quickMatchPlayerBJoinsPLayerA() throws InterruptedException {
        MatchManager matchManager = newManager();

        Waiting aliceResult = assertInstanceOf(Waiting.class, matchManager.quickMatch(ALICE));
        Paired bobResult = assertInstanceOf(Paired.class, matchManager.quickMatch(BOB));

        assertEquals(aliceResult.gameId(), bobResult.gameId());
        awaitEvent(sinks.get(aliceResult.gameId()), OpponentJoined.class);

    }
    @Test
    void concurrentQuickMatchesPairEveryoneWithoutDoublePairing() throws InterruptedException {
        MatchManager manager = newManager();
        int playerCount = 50;

        List<QuickMatchResult> results =
                runConcurrently(playerCount, i -> manager.quickMatch(PlayerId.of("p" + i)));

        long paired  = results.stream().filter(r -> r instanceof Paired).count();
        long waiting = results.stream().filter(r -> r instanceof Waiting).count();
        assertEquals(playerCount / 2, paired);
        assertEquals(playerCount / 2, waiting);

        List<GameId> pairedGameIds = results.stream()
                .filter(Paired.class::isInstance).map(Paired.class::cast).map(Paired::gameId).toList();
        assertEquals(pairedGameIds.size(), Set.copyOf(pairedGameIds).size());
    }

    @Test
    void quickMatchSkipsStaleWaiter(){
        MatchManager manager= newManager();
        manager.quickMatch(ALICE);
        manager.markWaitingStale();
        QuickMatchResult bobResult = manager.quickMatch(BOB);

        assertInstanceOf(Waiting.class, bobResult);
    }

    @Test
    void quickMatchDoesNotPairAPlayerWithThemselves() {
        MatchManager manager = newManager();

        Waiting first  = assertInstanceOf(Waiting.class, manager.quickMatch(ALICE));
        Waiting second = assertInstanceOf(Waiting.class, manager.quickMatch(ALICE));

        assertEquals(first.gameId(), second.gameId());
    }

    @Test
    void gameOfReturnsTheCreatorsGame() {
        MatchManager manager = newManager();
        GameHandle handle = manager.create(ALICE);
        assertEquals(handle.gameId(), manager.gameOf(ALICE).orElseThrow());
    }

    @Test
    void gameOfReturnsAJoinersGame() {
        MatchManager manager = newManager();
        GameHandle handle = manager.create(ALICE);
        manager.join(BOB, handle.code());
        assertEquals(handle.gameId(), manager.gameOf(BOB).orElseThrow());
    }

    @Test
    void gameOfReturnsTheSameGameForBothQuickMatchedPlayers() {
        MatchManager manager = newManager();
        Waiting waiting = assertInstanceOf(Waiting.class, manager.quickMatch(ALICE));
        Paired paired = assertInstanceOf(Paired.class, manager.quickMatch(BOB));

        assertEquals(waiting.gameId(), manager.gameOf(ALICE).orElseThrow());
        assertEquals(paired.gameId(), manager.gameOf(BOB).orElseThrow());
        assertEquals(manager.gameOf(ALICE), manager.gameOf(BOB));
    }

    @Test
    void disposeClearsPlayerToGameForBothPlayers() {
        MatchManager manager = newManager();
        GameHandle handle = manager.create(ALICE);
        manager.join(BOB, handle.code());

        manager.dispose(handle.gameId());

        assertTrue(manager.gameOf(ALICE).isEmpty());
        assertTrue(manager.gameOf(BOB).isEmpty());
    }

    @Test
    void gameOfIsEmptyForAPlayerNotInAGame() {
        MatchManager manager = newManager();
        assertTrue(manager.gameOf(PlayerId.of("nobody")).isEmpty());
    }

}
