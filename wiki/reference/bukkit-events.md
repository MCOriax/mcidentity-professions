# Events

In `io.github.mcoriax.mcidentityprofessions.bukkit.event`. Both are cancellable and fired before the change, for what a player does with the command or the menu.

| Event | Fired before | Values |
|---|---|---|
| `MCProfessionEquipEvent` | A player puts a profession on | `getPlayer()`, `getProfessionCode()`, `getPreviousProfession()` |
| `MCProfessionUnequipEvent` | A player takes it off | `getPlayer()`, `getProfessionCode()` |
