package com.gui.hidden_fleet.web;

import com.gui.hidden_fleet.actors.events.Event;
import com.gui.hidden_fleet.actors.events.EventSink;
import com.gui.hidden_fleet.actors.events.EventSinkFactory;
import com.gui.hidden_fleet.domain.GameId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessageSendingOperations;

public class StompEventGateway implements EventSinkFactory {

    private static final Logger log = LoggerFactory.getLogger(StompEventGateway.class);

    private final SimpMessageSendingOperations messaging;
    private final WireTranslator translator;

    public StompEventGateway(SimpMessageSendingOperations messaging, WireTranslator translator) {
        this.messaging = messaging;
        this.translator = translator;
    }

    @Override
    public EventSink create(GameId gameId) {
        return event -> deliver(gameId, event);
    }

    private void deliver(GameId gameId, Event event) {
        try {
            messaging.convertAndSendToUser(
                    event.recipient().value(),
                    Destinations.GAME_QUEUE,
                    translator.toEnvelope(event));
        } catch (RuntimeException e) {
            log.warn("Failed to deliver {} to {} in game {}",
                    event.getClass().getSimpleName(), event.recipient(), gameId, e);
        }
    }
}