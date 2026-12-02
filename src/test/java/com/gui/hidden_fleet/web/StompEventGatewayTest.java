package com.gui.hidden_fleet.web;

import com.gui.hidden_fleet.actors.GameActor;
import com.gui.hidden_fleet.actors.commands.FireCommand;
import com.gui.hidden_fleet.actors.commands.JoinCommand;
import com.gui.hidden_fleet.actors.events.EventSink;
import com.gui.hidden_fleet.actors.events.GameStarted;
import com.gui.hidden_fleet.actors.events.OpponentJoined;
import com.gui.hidden_fleet.domain.Coordinate;
import com.gui.hidden_fleet.domain.Game;
import com.gui.hidden_fleet.domain.GameId;
import com.gui.hidden_fleet.domain.PlayerId;
import com.gui.hidden_fleet.web.dto.Envelope;
import com.gui.hidden_fleet.web.dto.ErrorDto;
import com.gui.hidden_fleet.web.dto.GameStartedDto;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StompEventGatewayTest {

    private final CapturingMessagingTemplate messaging = new CapturingMessagingTemplate();
    private final StompEventGateway gateway = new StompEventGateway(messaging, new WireTranslator());

    private final PlayerId alice = PlayerId.of("alice");
    private final PlayerId bob = PlayerId.of("bob");

    @Test
    void deliversTheEnvelopeToTheRecipientsGameQueue() {
        EventSink sink = gateway.create(GameId.random());

        sink.emit(new GameStarted(alice, true));

        assertEquals(
                List.of(new CapturingMessagingTemplate.Sent(
                        "alice", Destinations.GAME_QUEUE,
                        new Envelope("gameStarted", new GameStartedDto(true)))),
                messaging.sent());
    }

    @Test
    void eachEventGoesOnlyToItsOwnRecipient() {
        EventSink sink = gateway.create(GameId.random());

        sink.emit(new GameStarted(alice, true));
        sink.emit(new GameStarted(bob, false));
        sink.emit(new OpponentJoined(alice));

        List<String> users = messaging.sent().stream()
                .map(CapturingMessagingTemplate.Sent::user)
                .toList();
        assertEquals(List.of("alice", "bob", "alice"), users);
    }
    @Test
    void aFailedDeliveryNeverEscapesTheSink() {
        messaging.failDeliveriesOf("gameStarted");
        EventSink sink = gateway.create(GameId.random());

        assertDoesNotThrow(() -> sink.emit(new GameStarted(alice, true)));
    }

    @Test
    void aFailedDeliveryNeitherStopsTheActorNorFakesAnError() throws InterruptedException {
        messaging.failDeliveriesOf("opponentJoined");
        GameId gameId = GameId.random();
        GameActor actor = new GameActor(new Game(gameId, alice), gateway.create(gameId));
        actor.start();

        actor.send(new JoinCommand(bob));
        actor.send(new FireCommand(alice, new Coordinate(0, 0)));
        actor.stop();
        assertTrue(actor.awaitTermination(Duration.ofSeconds(2)));

        assertEquals(
                List.of(new CapturingMessagingTemplate.Sent(
                        "alice", Destinations.GAME_QUEUE,
                        new Envelope("error", new ErrorDto("Game is not in progress")))),
                messaging.sent());
    }
}