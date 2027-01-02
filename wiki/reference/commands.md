# Commands

| Command | Does | Permission (`mcoriax.mcidentity.professions.command.`) | Default |
|---|---|---|---|
| `/profession` | Opens the profession menu | `use` | everyone |
| `/profession help` | Lists what you may use | `help` | everyone |
| `/profession check` | Worn profession, level, EXP | `check` | everyone |
| `/profession wear <profession>` | Wears a profession | `wear` | everyone |
| `/profession unwear` | Back to the base `player` profession | `unwear` | everyone |
| `/profession set <player> <profession>` | Sets the profession of an online player, also from the console. No wearing permission or cooldown applies | `set` | OP |
| `/profession usage [player]` | Professions worn most, by online play time, of one player or of all | `usage` | OP |
| `/profession wearers <profession>` | How many players wore it, and the last 10 times with start, end and why | `wearers` | OP |
| `/profession dropondeath <profession> [true\|false]` | Whether a player who dies loses the profession. Default false | `dropondeath` | OP |
| `/profession version check` | Looks for a newer version | `version` | OP |
| `/profession ask <text>`, `/profession chat` | Asks the AI, needs MCAgentsChat | `ask`, `chat` | everyone |
| `/profession log` | Event and audit log | `log` | OP |

Wearing a profession also needs `mcoriax.mcidentity.profession.<code>` or `mcoriax.mcidentity.profession.*` (default: everyone). Stats are spent with `/identity stats` of MCIdentity.
