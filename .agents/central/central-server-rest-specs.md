---
name: Central Server Routes
description: The profession routes of the MCEngine central server used with database.type central.
tags:
  - agents/domain
updated: 2026-12-29
---

# Central Server Routes

`common/central/ProfessionCentralServer` calls `server-axum` under `/api/mcidentity`, through MCIdentity's `CentralStorageClient`. Stats routes belong to MCIdentity.

| Method and path | Body / answer |
|---|---|
| `GET /health` | `200` when ready. |
| `POST /v1/professions`, `GET /v1/professions` | `{systemCode, displayName}` |
| `GET` / `PUT /v1/players/:uuid/profession` | `{professionCode}`; `404` when none |
| `GET` / `PUT /v1/players/:uuid/professions/:code/progress` | `{level, exp}`; `PUT` takes an optional `expected{level, exp}` and answers `409 progress_changed` |
| `GET` / `PUT /v1/professions/:code/drop-on-death` | `{dropOnDeath}`; `404` when no such profession |
| `POST /v1/profession-wears` | `{playerUuid, professionCode?, cause}` answers `{changed}` |
| `POST /v1/profession-wears/time` | `{playerUuid, seconds}` |
| `GET /v1/profession-wears/totals?player=` | `[{professionCode, wearers, times, playedSeconds}]` |
| `GET /v1/profession-wears?profession=&limit=` | `[{playerUuid, professionCode, wornAt, wornCause, removedAt?, removedCause?, replacedBy?, playedSeconds}]` |
