package io.github.mcoriax.mcidentityprofessions.bukkit.event;

import org.bukkit.Bukkit;
import org.bukkit.event.Event;

/**
 * Base class for all events of this plugin.
 * Supports Folia's asynchronous execution context.
 */
public abstract class MCProfessionEvent extends Event {

    /**
     * Constructor for MCProfessionEvent.
     * Automatically determines if the event is asynchronous based on the current thread.
     */
    protected MCProfessionEvent() {
        super(!Bukkit.isPrimaryThread());
    }
}
