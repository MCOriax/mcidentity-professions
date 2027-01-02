package io.github.mcoriax.mcidentityprofessions.api.model;

/**
 * How much a profession has been worn.
 *
 * @param professionCode The profession.
 * @param wearers        How many different players have worn it.
 * @param times          How many times it was put on.
 * @param playedSeconds  Online time spent wearing it, all wearers together.
 */
public record WearTotal(String professionCode, long wearers, long times, long playedSeconds) {
}
