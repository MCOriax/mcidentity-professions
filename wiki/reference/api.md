# API

Take `MCIdentityProfessionsProvider` from the services manager:

```java
MCIdentityProfessionsProvider provider =
    getServer().getServicesManager().load(MCIdentityProfessionsProvider.class);
```

Depend on `io.github.mcoriax:mcidentity-professions-bukkit`; MCIdentity comes with it.

| Function | Does |
|---|---|
| `registerProfession`, `registerProfessions` | Adds professions |
| `getProfessions`, `getProfession`, `hasProfession` | Reads them |
| `getSession`, `getActiveProfession`, `loadActiveProfession` | What the identity key a player wears holds. Empty without a key. |
| `setActiveProfession`, `clearActiveProfession` | Changes it |
| `recordWear`, `addWornTime`, `getWearTotals`, `getWears` | Wear history and online play time |
| `awardExp` | Gives EXP |
| `getProgress`, `updateProgress` | Level and EXP |
| `registerEffect` | Runs code while a profession is worn |

Each job has a complete example under [`skills/`](../../skills). Stats and health belong to MCIdentity's `MCIdentityProvider`.
