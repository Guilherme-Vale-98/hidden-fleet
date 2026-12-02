package com.gui.hidden_fleet.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.messaging.converter.StringMessageConverter;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.web.socket.sockjs.client.SockJsClient;
import org.springframework.web.socket.sockjs.client.WebSocketTransport;

import java.lang.reflect.Type;
import java.security.Principal;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class WebSocketConfigTest {

    @Controller
    static class EchoController {
        private final SimpMessagingTemplate template;
        EchoController(SimpMessagingTemplate template) { this.template = template; }

        @MessageMapping("/echo")
        void echo(String message, Principal principal) {
            template.convertAndSendToUser(principal.getName(), "/queue/echo", message);
        }
    }

    @TestConfiguration
    static class EchoTestConfig {
        @Bean
        EchoController echoController(SimpMessagingTemplate template) {
            return new EchoController(template);
        }
    }

    @LocalServerPort
    int port;

    @Test
    void perUserSendReachesTheClient() throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(
                new SockJsClient(List.of(new WebSocketTransport(new StandardWebSocketClient()))));
        client.setMessageConverter(new StringMessageConverter());

        BlockingQueue<String> received = new LinkedBlockingQueue<>();

        StompSession session = client
                .connectAsync("http://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {})
                .get(3, TimeUnit.SECONDS);

        session.subscribe("/user/queue/echo", new StompFrameHandler() {
            @Override public Type getPayloadType(StompHeaders headers) { return String.class; }
            @Override public void handleFrame(StompHeaders headers, Object payload) {
                received.add((String) payload);
            }
        });

        Thread.sleep(1000);
        session.send("/app/echo", "ping");

        assertEquals("ping", received.poll(3, TimeUnit.SECONDS));
    }
}


