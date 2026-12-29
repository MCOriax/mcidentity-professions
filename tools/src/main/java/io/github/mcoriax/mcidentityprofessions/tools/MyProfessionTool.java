package io.github.mcoriax.mcidentityprofessions.tools;

/**
 * Reports the calling player's worn profession: its level and EXP. Read-only, and limited to the caller's own data.
 */
public final class MyProfessionTool extends OwnProfessionTool {

    /**
     * The name the AI calls this tool by.
     */
    public static final String NAME = "mcidentity_get_my_profession";

    /**
     * What the tool does, as shown to the AI.
     */
    static final String DESCRIPTION = "Get the profession the calling player wears in MCIdentity: its name, "
        + "level and level cap, and EXP towards the next level. "
        + "Takes no arguments and only ever reads the caller's own data.";

    /**
     * Creates the tool.
     * @param port The server port the profession is read through.
     */
    public MyProfessionTool(ProfessionToolPort port) {
        super(port, NAME, DESCRIPTION, MyProfessionTool::format);
    }

    /**
     * Formats the worn profession for the AI.
     * @param identity The player's snapshot.
     * @return The answer text.
     */
    static String format(ProfessionSnapshot identity) {
        StringBuilder out = new StringBuilder("Worn profession:\n");
        out.append("- Profession: ").append(identity.professionName())
            .append(" (").append(identity.professionCode()).append(")\n");
        out.append("- Base profession: ").append(identity.baseProfession() ? "yes" : "no").append('\n');
        out.append("- Level: ").append(identity.level())
            .append(" (cap: ").append(PlayerToolSupport.formatCap(identity.maxLevel())).append(")\n");
        out.append("- EXP: ").append(identity.exp()).append(" / ").append(identity.expPerLevel())
            .append(" towards the next level");
        return out.toString();
    }
}
