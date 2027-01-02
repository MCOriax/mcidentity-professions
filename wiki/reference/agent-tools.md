# AI Tools

With MCAgents installed, the AI can call:

| Tool | Answers | Permission |
|---|---|---|
| `mcidentity_get_my_profession` | The profession you wear, its level and EXP | `mcoriax.mcidentity.professions.tool.mcidentity_get_my_profession`, everyone |
| `mcidentity_set_player_profession` | Sets the profession of an online player, after a person confirms. Also a reward other plugins can store | `mcoriax.mcidentity.professions.tool.mcidentity_set_player_profession`, OP |
| `mcidentity_get_profession_usage` | Professions worn most, or who wore one | `mcoriax.mcidentity.professions.tool.mcidentity_get_profession_usage`, OP |
| `mcidentity_set_profession_drop_on_death` | Reads or sets drop_on_death, after a person confirms | `mcoriax.mcidentity.professions.tool.mcidentity_set_profession_drop_on_death`, OP |

The first one reads only the caller's own data.
