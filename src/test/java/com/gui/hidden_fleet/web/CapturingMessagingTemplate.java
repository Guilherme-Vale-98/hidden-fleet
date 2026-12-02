package com.gui.hidden_fleet.web;

import com.gui.hidden_fleet.web.dto.Envelope;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class CapturingMessagingTemplate extends SimpMessagingTemplate {

    record Sent(String user, String destination, Object payload) {
    }

    private final List<Sent> sent = new CopyOnWriteArrayList<>();
    private final Set<String> failingTypes = ConcurrentHashMap.newKeySet();
    CapturingMessagingTemplate() {
        super((message, timeout) -> true);
    }
    void failDeliveriesOf(String envelopeType) {
        failingTypes.add(envelopeType);
    }
    @Override
    public void convertAndSendToUser(String user, String destination, Object payload) {
        if (payload instanceof Envelope envelope && failingTypes.contains(envelope.type())) {
            throw new MessageDeliveryException("simulated delivery failure");
        }
        sent.add(new Sent(user, destination, payload));
    }    List<Sent> sent() {
        return List.copyOf(sent);
    }
}
