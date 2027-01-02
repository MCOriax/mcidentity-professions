package io.github.mcoriax.mcidentityprofessions.common;

import io.github.mcengine.mclibs.api.log.LogEntry;
import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks which changes of a profession reach the log. */
class ProfessionLogEntriesTest {

    private static final UUID PLAYER = new UUID(0, 1);

    private final List<String> written = new ArrayList<>();
    private long now;
    private final IMCIdentityProfessionsDB storage = PluginLog.to(this::write)
        .observe(IMCIdentityProfessionsDB.class, fake(), new ProfessionLogEntries(() -> now)::describe);
    private Object answer;

    @Test
    void changesAreWrittenAndReadsAreNot() {
        storage.setActiveProfession(PLAYER, "miner");
        storage.updateProgress(PLAYER, "miner", new ProfessionProgressRecord(3, 40));
        storage.getActiveProfession(PLAYER);

        assertEquals(String.join("\n",
            "profession.changed {profession=miner, result=done}",
            "progress.set {profession=miner, level=3, exp=40, result=done}"),
            String.join("\n", written));
    }

    @Test
    void dropOnDeathIsWrittenOnlyWhenStored() {
        answer = true;
        storage.setDropOnDeath("miner", true);
        storage.isDropOnDeath("miner");
        answer = false;
        storage.setDropOnDeath("nobody", true);

        assertEquals(List.of("profession.drop_on_death_changed {profession=miner, drop_on_death=true, result=done}"),
            written);
    }

    @Test
    void expIsWrittenOnceAMinuteAndNothingOfItIsLost() {
        gain(1, 0, 1, 10);
        now = 30_000;
        gain(1, 10, 1, 20);
        now = 60_000;
        gain(1, 20, 1, 30);

        assertEquals(List.of(
            "exp.changed {profession=miner, level=1, exp=10, before=1 / 0, result=done}",
            "exp.changed {profession=miner, level=1, exp=30, before=1 / 10, result=done}"), written);
    }

    @Test
    void everyLevelIsWrittenAndALostRaceIsNot() {
        gain(1, 90, 2, 5);
        gain(2, 5, 3, 0);
        answer = false;
        storage.replaceProgress(PLAYER, "miner", Optional.empty(), new ProfessionProgressRecord(9, 0));

        assertEquals(List.of(
            "level.changed {profession=miner, level=2, exp=5, before=1, result=done}",
            "level.changed {profession=miner, level=3, exp=0, before=2, result=done}"), written);
    }

    private void gain(int level, int exp, int newLevel, int newExp) {
        answer = true;
        storage.replaceProgress(PLAYER, "miner", Optional.of(new ProfessionProgressRecord(level, exp)),
            new ProfessionProgressRecord(newLevel, newExp));
    }

    /** A storage that answers every call with {@link #answer}. */
    private IMCIdentityProfessionsDB fake() {
        return (IMCIdentityProfessionsDB) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{IMCIdentityProfessionsDB.class},
            (proxy, method, arguments) -> CompletableFuture.completedFuture(answer));
    }

    private void write(LogEntry entry) {
        assertEquals(entry.type().startsWith("profession.drop") ? null : PLAYER, entry.playerId());
        written.add(entry.type() + " " + entry.attributes());
    }
}
