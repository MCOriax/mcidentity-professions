package io.github.mcoriax.mcidentityprofessions.bukkit.profession;

import io.github.mcoriax.mcidentityprofessions.bukkit.MCIdentityProfessionsLifecycle;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.function.ObjLongConsumer;

/**
 * Counts the online time of each player, for what they wear at that moment. Time offline is never counted.
 */
public final class WearClock {

    private static final long FLUSH_TICKS = 20L * 60 * 5;

    private final Map<UUID, Long> since = new ConcurrentHashMap<>();
    private final ObjLongConsumer<UUID> add;
    private final LongSupplier now;

    WearClock(ObjLongConsumer<UUID> add, LongSupplier now) {
        this.add = add;
        this.now = now;
    }

    public static WearClock of(MCIdentityProfessionsLifecycle lifecycle) {
        return new WearClock((player, seconds) -> lifecycle.provider().addWornTime(player, seconds),
            System::currentTimeMillis);
    }

    /** Starts counting for a player who is online. */
    public void start(UUID player) {
        since.put(player, now.getAsLong());
    }

    /** Stores the time counted so far and keeps counting. */
    public void flush(UUID player) {
        since.computeIfPresent(player, (id, from) -> {
            long seconds = (now.getAsLong() - from) / 1000;
            if (seconds == 0) {
                return from;
            }
            add.accept(id, seconds);
            return from + seconds * 1000;
        });
    }

    /** Stores the time counted and stops, for a player who leaves. */
    public void stop(UUID player) {
        flush(player);
        since.remove(player);
    }

    public void flushAll() {
        since.keySet().forEach(this::flush);
    }

    /** Stores the time every few minutes, so a crash loses little. */
    public void flushRegularly(MCIdentityProfessionsLifecycle lifecycle) {
        lifecycle.scheduler().runGlobalLater(() -> {
            flushAll();
            flushRegularly(lifecycle);
        }, FLUSH_TICKS);
    }
}
