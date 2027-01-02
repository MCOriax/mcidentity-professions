# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcidentity-professions` builds MCIdentityProfessions, the profession add-on of MCIdentity for SpigotMC, PaperMC and Folia, shipped as one universal jar. Professions, level and EXP belong to the identity key a player wears; without a key there is none.

## Tech Stack

- Java 25, Gradle with the committed wrapper, `io.github.mcengine.build-logic`
- MCIdentity 10.0.0 (`mcidentity-core-version`) and MCLibs, both hard dependencies, never shaded
- Version 0.6.0 in `project-version` of `gradle.properties`, group `io.github.mcoriax`

## Documentation

- [Repository Map](.agents/architecture/repository-map.md): modules, commands, tests
- [Repository Rules](.agents/architecture/repository-rules.md): boundaries for any change
- [Central Server Routes](.agents/central/central-server-rest-specs.md): the REST contract

## Skills

For changing this repository:

- [Add EXP Action](.agents/skills/add-exp-action/SKILL.md)
- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md)
- [Create Database Backend](.agents/skills/create-database-backend/SKILL.md)
- [Folia Compatibility Check](.agents/skills/folia-compatibility-check/SKILL.md)
- [Publish a Release](.agents/skills/publish-release/SKILL.md)
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md)

Published skills for developers of other plugins are in [`skills/`](skills).

## State and History

- [Project Status](.agents/state/project-status.md)
- [Open Work](.agents/state/open-work.md)
- [Known Issues](.agents/state/known-issues.md)
- [History Index](.agents/history/history-index.md)
- [Decisions Index](.agents/decisions/decisions-index.md)

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
