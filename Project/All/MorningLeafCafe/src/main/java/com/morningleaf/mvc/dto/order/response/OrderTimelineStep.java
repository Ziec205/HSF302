package com.morningleaf.mvc.dto.order.response;

import java.time.LocalDateTime;

/** One step of the order timeline on the customer's order detail page (A7). */
public class OrderTimelineStep {

    /** Step states: reached, where the order is now, not reached yet, or stopped (cancelled / rejected / expired / no-show). */
    public enum State { DONE, CURRENT, TODO, STOPPED }

    private final String label;
    private final String description;
    private final String icon;
    private final LocalDateTime time;
    private final State state;

    public OrderTimelineStep(String label, String description, String icon, LocalDateTime time, State state) {
        this.label = label;
        this.description = description;
        this.icon = icon;
        this.time = time;
        this.state = state;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public String getIcon() {
        return icon;
    }

    public LocalDateTime getTime() {
        return time;
    }

    public State getState() {
        return state;
    }
}
