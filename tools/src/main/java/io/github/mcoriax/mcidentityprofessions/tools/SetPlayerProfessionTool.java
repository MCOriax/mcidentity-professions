package io.github.mcoriax.mcidentityprofessions.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Sets the profession of a player. It is an operator's tool, and also a reward another plugin can store.
 */
public final class SetPlayerProfessionTool implements AgentTool {

    public static final String NAME = "mcidentity_set_player_profession";

    private final ProfessionToolPort port;

    /**
     * @param port Makes the change.
     */
    public SetPlayerProfessionTool(ProfessionToolPort port) {
        this.port = Objects.requireNonNull(port, "port");
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "Set the profession an online player wears in MCIdentity.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\":\"object\",\"properties\":{"
            + "\"player\":{\"type\":\"string\",\"description\":\"The name of an online player\"},"
            + "\"profession\":{\"type\":\"string\",\"description\":\"The profession code\"}},"
            + "\"required\":[\"player\",\"profession\"],\"additionalProperties\":false}";
    }

    @Override
    public List<String> getCategories() {
        return List.of("profession", REWARD_CATEGORY);
    }

    @Override
    public String getPermission() {
        return "mcoriax.mcidentity.professions.tool." + NAME;
    }

    @Override
    public boolean needsConfirmation() {
        return true;
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return port.setProfession(String.valueOf(arguments.getOrDefault("player", "")),
                String.valueOf(arguments.getOrDefault("profession", "")))
            .exceptionally(ex -> "Error: The profession could not be set.");
    }
}
