---
name: 0001 Professions Have Their Own Repository
description: Professions moved out of MCIdentity into this add-on.
tags:
  - agents/decision
date: 2026-12-29
status: accepted
---

# 0001 Professions Have Their Own Repository

## Context

The owner wants MCIdentity to hold only what every add-on shares. Profession API lives with professions, and a profession add-on depends on this plugin only.

## Decision

MCIdentityProfessions owns professions, progress, EXP, effects, wearing and the menu. MCIdentity 9.0.0 keeps the character and stats, and offers `IdentityDisplay` and `MCIdentityDodgeEvent` as hooks.

## Consequences

- Add-ons written for the profession API of MCIdentity 8 change package and artifact names.
- Data stays: table names, central routes and wear permissions are unchanged. The default SQLite file is now `mcidentityprofessions.db`, so a SQLite server copies `mcidentity.db` to it.
