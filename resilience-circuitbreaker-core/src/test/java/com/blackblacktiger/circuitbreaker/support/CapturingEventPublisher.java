package com.blackblacktiger.circuitbreaker.support;

import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEvent;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventPublisher;
import com.blackblacktiger.circuitbreaker.event.CircuitBreakerEventType;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class CapturingEventPublisher implements CircuitBreakerEventPublisher {

    private final List<CircuitBreakerEvent> events = new CopyOnWriteArrayList<>();

    @Override
    public void publish(CircuitBreakerEvent event) {
        events.add(event);
    }

    public List<CircuitBreakerEvent> events() {
        return List.copyOf(events);
    }

    public List<CircuitBreakerEvent> eventsOfType(CircuitBreakerEventType type) {
        List<CircuitBreakerEvent> matched = new ArrayList<>();
        for (CircuitBreakerEvent event : events) {
            if (event.type() == type) {
                matched.add(event);
            }
        }
        return matched;
    }

    public void clear() {
        events.clear();
    }
}
