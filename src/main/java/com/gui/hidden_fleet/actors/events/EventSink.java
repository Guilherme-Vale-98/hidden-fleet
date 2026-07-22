package com.gui.hidden_fleet.actors.events;

import com.gui.hidden_fleet.actors.events.Event;

public interface EventSink {
    void emit(Event e);
}
