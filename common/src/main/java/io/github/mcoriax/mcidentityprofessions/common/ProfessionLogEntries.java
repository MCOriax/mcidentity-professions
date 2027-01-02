package io.github.mcoriax.mcidentityprofessions.common;

import io.github.mcengine.mclibs.common.log.LogDraft;
import io.github.mcengine.mclibs.common.log.PluginLog;
import io.github.mcoriax.mcidentityprofessions.api.db.IMCIdentityProfessionsDB;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionProgress;
import io.github.mcoriax.mcidentityprofessions.common.model.ProfessionProgressRecord;

import java.util.Optional;
import java.util.UUID;
import java.util.function.LongSupplier;

/** Says what a change of an identity writes to the log. */
final class ProfessionLogEntries {

    private final ExpEntries exp;

    ProfessionLogEntries(LongSupplier clock) {
        this.exp = new ExpEntries(clock);
    }

    /** Returns the storage with a log entry for every change it is asked for. */
    static IMCIdentityProfessionsDB record(IMCIdentityProfessionsDB database, PluginLog log) {
        return log.observe(IMCIdentityProfessionsDB.class, database, new ProfessionLogEntries(System::currentTimeMillis)::describe);
    }

    /** Describes a call of the storage; null when it only reads. */
    LogDraft describe(String method, Object[] arguments, Object answer) {
        return switch (method) {
            case "setActiveProfession" -> LogDraft.activity("profession.changed").player((UUID) arguments[0])
                .with("profession", arguments[1]);
            case "updateProgress" -> progress(LogDraft.audit("progress.set"), arguments, (ProfessionProgress) arguments[2]);
            case "replaceProgress" -> Boolean.TRUE.equals(answer) ? gained(arguments) : null;
            case "recordWear" -> Boolean.TRUE.equals(answer)
                ? LogDraft.activity("profession.wear").player((UUID) arguments[0])
                    .with("profession", arguments[1]).with("cause", arguments[2])
                : null;
            case "setDropOnDeath" -> Boolean.TRUE.equals(answer)
                ? LogDraft.audit("profession.drop_on_death_changed").with("profession", arguments[0])
                    .with("drop_on_death", arguments[1])
                : null;
            default -> null;
        };
    }

    private LogDraft gained(Object[] arguments) {
        ProfessionProgress before = ((Optional<?>) arguments[2])
            .map(ProfessionProgress.class::cast).orElseGet(ProfessionProgressRecord::starting);
        ProfessionProgress after = (ProfessionProgress) arguments[3];
        if (before.getLevel() != after.getLevel()) {
            return progress(LogDraft.activity("level.changed"), arguments, after).with("before", before.getLevel());
        }
        return exp.start((UUID) arguments[0], (String) arguments[1], before, after)
            .map(start -> progress(LogDraft.activity("exp.changed"), arguments, after)
                .with("before", start.getLevel() + " / " + start.getExp())).orElse(null);
    }

    private static LogDraft progress(LogDraft entry, Object[] arguments, ProfessionProgress now) {
        return entry.player((UUID) arguments[0]).with("profession", arguments[1])
            .with("level", now.getLevel()).with("exp", now.getExp());
    }


}
