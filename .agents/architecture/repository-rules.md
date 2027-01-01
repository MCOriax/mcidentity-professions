---
name: Repository Rules
description: Boundaries and invariants every change keeps.
tags:
  - agents/domain
updated: 2026-12-29
---

# Repository Rules

- `MCIdentityProfessionsProvider` holds the whole API and only delegates. `MCIdentityProfessionsPlugin` only hands server calls to the lifecycle.
- `api`, `common` and `tools` never import a platform type. Platform code reaches storage only through the provider.
- Nothing blocks the game thread. World and player work runs through the MCLibs `PlatformScheduler`.
- MCIdentity owns the character, stats, stat effects, action bar and name tag. Reach them through `MCIdentityProvider`; add text with `registerDisplay`.
- The published modules declare the MCIdentity artifacts as `api`, so an add-on depends on this plugin alone. Keep it that way.
- Wear permissions stay `mcoriax.mcidentity.profession.<code>`, table names and `NamespacedKey` namespace `mcidentity` stay: servers have data under them.
- EXP from damage is read at `HIGH`, before MCIdentity rewrites the event at `HIGHEST`. A dodge is rewarded from `MCIdentityDodgeEvent`.
- Every command and non-public tool has a permission node.
- Every storage change is written to the log of MCLibs: `ProfessionLogEntries`. Never log a secret, chat text, a place or an item.
- Never change `project-version` without the owner's approval.
