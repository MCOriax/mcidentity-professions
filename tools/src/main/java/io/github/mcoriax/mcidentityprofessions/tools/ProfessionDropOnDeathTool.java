package io.github.mcoriax.mcidentityprofessions.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Reads or sets drop_on_death of a profession. It is an operator's tool.
 */
public final class ProfessionDropOnDeathTool implements AgentTool {

    public static final String NAME = "mcidentity_set_profession_drop_on_death";

    private final ProfessionToolPort port;

    /**
     * @param port Makes the change.
     */
    public ProfessionDropOnDeathTool(ProfessionToolPort port) {
        this.port = Objects.requireNonNull(port, "port");
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "Set whether a player who dies loses a profession. Leave the value out to read it.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\":\"object\",\"properties\":{"
            + "\"profession\":{\"type\":\"string\",\"description\":\"The profession code\"},"
            + "\"drop_on_death\":{\"type\":\"boolean\"}},"
            + "\"required\":[\"profession\"],\"additionalProperties\":false}";
    }

    @Override
    public List<String> getCategories() {
        return List.of("profession");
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
        return port.dropOnDeath(String.valueOf(arguments.getOrDefault("profession", "")),
                String.valueOf(arguments.getOrDefault("drop_on_death", "")))
            .exceptionally(ex -> "Error: The setting could not be read or stored.");
    }
}
