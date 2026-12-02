package com.gui.hidden_fleet.web;

import com.gui.hidden_fleet.actors.RecordingEventSink;
import com.gui.hidden_fleet.actors.events.ErrorEvent;
import com.gui.hidden_fleet.actors.events.Event;
import com.gui.hidden_fleet.actors.events.EventSinkFactory;
import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;
import com.gui.hidden_fleet.matchmaking.GameCodeGenerator;
import com.gui.hidden_fleet.matchmaking.MatchManager;
import com.gui.hidden_fleet.web.dto.Envelope;
import com.gui.hidden_fleet.web.dto.FirePayload;
import com.gui.hidden_fleet.web.dto.GameCreatedDto;
import com.gui.hidden_fleet.web.dto.JoinPayload;
import org.junit.jupiter.api.Test;

import java.security.Principal;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.fail;

class GameControllerTest {

    private static final Principal ALICE = () -> "alice";
    private static final Principal BOB = () -> "bob";
    private static final PlayerId ALICE_ID = PlayerId.of("alice");

    private final Map<GameId, RecordingEventSink> sinks = new ConcurrentHashMap<>();
    private final MatchManager manager = new MatchManager(recordingFactory(), new GameCodeGenerator());
    private final GameController controller = new GameController(manager, new WireTranslator());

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
    void createReturnsGameCreatedEnvelopeWithCode() {
        Envelope result = controller.create(ALICE);

        assertEquals("gameCreated", result.type());
        GameCreatedDto payload = assertInstanceOf(GameCreatedDto.class, result.payload());
        assertNotNull(payload.code());
    }

    @Test
    void joinWithUnknownCodeReturnsError() {
        Envelope result = controller.join(new JoinPayload("NOPE-NOPE"), BOB);

        assertEquals("error", result.type());
    }

    @Test
    void joinWithValidCodeReturnsJoined() {
        String code = ((GameCreatedDto) controller.create(ALICE).payload()).code();

        Envelope result = controller.join(new JoinPayload(code), BOB);

        assertEquals("joined", result.type());
    }

    @Test
    void joiningYourOwnGameReturnsError() {
        String code = ((GameCreatedDto) controller.create(ALICE).payload()).code();

        Envelope result = controller.join(new JoinPayload(code), ALICE);

        assertEquals("error", result.type());
    }

    @Test
    void quickMatchReturnsWaitingThenPaired() {
        assertEquals("waiting", controller.quickMatch(ALICE).type());
        assertEquals("paired", controller.quickMatch(BOB).type());
    }

    @Test
    void fireFromAPlayerNotInAGameDoesNotThrow() {
        assertDoesNotThrow(() -> controller.routeFireCommand(new FirePayload("A1"), ALICE));
    }

    @Test
    void fireIsRoutedToThePlayersGame() throws InterruptedException {
        controller.create(ALICE);
        GameId gameId = manager.gameOf(ALICE_ID).orElseThrow();

        controller.routeFireCommand(new FirePayload("A1"), ALICE);

        awaitEvent(sinks.get(gameId), ErrorEvent.class);
    }
}
