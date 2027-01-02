# AI Tools

With MCAgents installed, the AI can call:

| Tool | Answers | Permission |
|---|---|---|
| `mcidentity_get_my_profession` | The profession you wear, its level and EXP | `mcoriax.mcidentity.professions.tool.mcidentity_get_my_profession`, everyone |
| `mcidentity_set_player_profession` | Sets the profession of an online player, after a person confirms. Also a reward other plugins can store | `mcoriax.mcidentity.professions.tool.mcidentity_set_player_profession`, OP |
| `mcidentity_get_profession_usage` | Professions worn most, or who wore one | `mcoriax.mcidentity.professions.tool.mcidentity_get_profession_usage`, OP |
| `mcidentity_read_profession` | The definition of a profession in the settings, or the codes of all | `mcoriax.mcidentity.professions.tool.mcidentity_read_profession`, OP |
| `mcidentity_create_profession` | Creates a profession with its levels, EXP actions, stats, skins and effects | `mcoriax.mcidentity.professions.tool.mcidentity_create_profession`, OP |
| `mcidentity_edit_profession` | Changes the given values of a profession | `mcoriax.mcidentity.professions.tool.mcidentity_edit_profession`, OP |
| `mcidentity_delete_profession` | Deletes a profession. Levels and EXP stay stored | `mcoriax.mcidentity.professions.tool.mcidentity_delete_profession`, OP |

The first one reads only the caller's own data.
