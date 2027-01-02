---
name: Repository Map
description: Modules, build and test commands and entry points.
tags:
  - agents/domain
updated: 2026-12-29
---

# Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Pure Java contracts and models: `IMCIdentityProfessionsDB`, `ProfessionDefinition`, `ProfessionSession`, effects. Published. |
| `common/` | `MCIdentityProfessionsProvider` (the one API file), progress, EXP ledger, storage backends, central client. Published. |
| `tools/` | The AI tools `mcidentity_get_my_profession` and `mcidentity_set_player_profession` (a `reward` tool). Bundled, not published. |
| `bukkit/` | Plugin class, `/profession`, menu, EXP listeners, events, the `IdentityDisplay` for MCIdentity. Published, and builds the server jar. |
| `skills/` | Published skills: public contract only. |
| `wiki/` | Human documentation. |

```bash
./gradlew build             # compile and test
./gradlew :bukkit:shadowJar # MCIdentityProfessions-{version}.jar
```

The build reads MCIdentity and MCLibs from GitHub Packages (`GITHUB_ACTOR`, `GITHUB_TOKEN`).
