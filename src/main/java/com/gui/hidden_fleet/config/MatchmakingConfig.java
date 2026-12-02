package com.gui.hidden_fleet.config;

import com.gui.hidden_fleet.actors.events.EventSinkFactory;
import com.gui.hidden_fleet.matchmaking.GameCodeGenerator;
import com.gui.hidden_fleet.matchmaking.MatchManager;
import com.gui.hidden_fleet.web.StompEventGateway;
import com.gui.hidden_fleet.web.WireTranslator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.SimpMessagingTemplate;

@Configuration
public class MatchmakingConfig {

    @Bean
    GameCodeGenerator gameCodeGenerator() {
        return new GameCodeGenerator();
    }

    @Bean
    EventSinkFactory eventSinkFactory(SimpMessageSendingOperations messagingTemplate,
                                      WireTranslator wireTranslator ) {
        return new StompEventGateway(messagingTemplate, wireTranslator);
    }

    @Bean
    MatchManager matchManager(EventSinkFactory eventSinkFactory, GameCodeGenerator gameCodeGenerator) {
        return new MatchManager(eventSinkFactory, gameCodeGenerator);
    }

    @Bean
    WireTranslator wireTranslator() {
        return new WireTranslator();
    }
}
