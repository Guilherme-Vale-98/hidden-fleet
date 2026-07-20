package com.gui.hidden_fleet.actors;

import com.gui.hidden_fleet.actors.events.Event;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;


public class RecordingEventSink implements EventSink {

    private final Queue<Event> events = new ConcurrentLinkedQueue<>();

    @Override
    public void emit(Event e) {
        events.add(e);
    }

    public List<Event> events() {
        return List.copyOf(events);
    }
}
