package io.github.mcoriax.mcidentityprofessions.bukkit.display;

import io.github.mcoriax.mcidentity.api.display.IdentityDisplay;
import io.github.mcoriax.mcidentityprofessions.api.model.ProfessionDefinition;
import io.github.mcoriax.mcidentityprofessions.common.MCIdentityProfessionsProvider;
import org.bukkit.ChatColor;

import java.util.Optional;
import java.util.UUID;

/** Shows the worn profession on MCIdentity's action bar and before the player's name. */
public final class ProfessionDisplay implements IdentityDisplay {

    private final MCIdentityProfessionsProvider provider;

    /**
     * @param provider The provider.
     */
    public ProfessionDisplay(MCIdentityProfessionsProvider provider) {
        this.provider = provider;
    }

    @Override
    public Optional<String> actionBar(UUID playerUuid) {
        return provider.getSession(playerUuid).map(session -> {
            ProfessionDefinition profession = provider.getProfession(session.professionCode());
            int level = session.progress().getLevel();
            return ChatColor.GREEN + (level >= profession.maxLevel() ? "MAX" : String.valueOf(level))
                + ChatColor.GRAY + " | " + ChatColor.WHITE + "[" + profession.displayName() + "]";
        });
    }

    @Override
    public Optional<String> namePrefix(UUID playerUuid) {
        return provider.getActiveProfession(playerUuid).map(code -> ChatColor.GRAY + "[" + ChatColor.WHITE
            + provider.getProfession(code).displayName() + ChatColor.GRAY + "]" + ChatColor.RESET);
    }
}
