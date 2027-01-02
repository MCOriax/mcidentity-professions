---
name: v0.5.0
description: Professions and levels belong to the identity key a player wears.
---

# 0.5.0

## Changed

- Professions, level and EXP belong to the worn identity key. Without a key there is none.
- The wear history has the causes `KEY` and `DEATH`.
- `loadSession` returns an `Optional`, and `ProfessionSession` has `keyUuid`.
- Needs MCIdentity 10.0.0.
- Progress saved by 0.4.0 was stored by player and is not carried over.
