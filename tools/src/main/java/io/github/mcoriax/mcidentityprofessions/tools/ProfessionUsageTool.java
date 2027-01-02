package io.github.mcoriax.mcidentityprofessions.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Reads the wear history. It is an operator's tool.
 */
public final class ProfessionUsageTool implements AgentTool {

    public static final String NAME = "mcidentity_get_profession_usage";

    private final ProfessionToolPort port;

    /**
     * @param port Reads the history.
     */
    public ProfessionUsageTool(ProfessionToolPort port) {
        this.port = Objects.requireNonNull(port, "port");
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public String getDescription() {
        return "Get the professions worn most, with online play time. Give a player for their own, "
            + "or a profession for how many players wore it and who wore it last.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\":\"object\",\"properties\":{"
            + "\"player\":{\"type\":\"string\",\"description\":\"A player name\"},"
            + "\"profession\":{\"type\":\"string\",\"description\":\"A profession code\"}},"
            + "\"additionalProperties\":false}";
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
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        return port.usage(String.valueOf(arguments.getOrDefault("player", "")),
                String.valueOf(arguments.getOrDefault("profession", "")))
            .exceptionally(ex -> "Error: The wear history could not be read.");
    }
}
