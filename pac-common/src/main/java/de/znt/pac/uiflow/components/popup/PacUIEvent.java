package de.znt.pac.uiflow.components.popup;

import de.znt.ZTypes.ZString;

public class PacUIEvent {
    private ZString event = new ZString("");

    public PacUIEvent()
    {
    }
    public ZString getUiEventModel()
    {
        return event;
    }

    public void setUiEventMessage(String message, String port, EventType eventType)
    {
        String jsonString = String.format("{\"message\":\"%s\", \"port\":\"%s\", \"eventType\":\"%s\"}",message,port,eventType);
        this.event.setStringValue(jsonString);
    }
    public String getUiEventMessage()
    {
        return this.event.getStringValue();
    }

    public enum EventType
    {
        FOCUS_PORT, FOCUS_PORT_CONTAINER
    }
}
