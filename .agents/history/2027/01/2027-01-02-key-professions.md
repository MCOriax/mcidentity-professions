---
name: Professions belong to identity keys
description: Profession, level and EXP are stored per identity key, 0.5.0.
tags:
  - agents/history
updated: 2027-01-02
---

# Professions belong to identity keys

- MCIdentity 10.0.0 gives stats to identity key items, so progress and the active profession are stored by key UUID. The column names stayed `player_uuid`. Nothing from 0.4.0 is carried over.
- Wear records and play time stay keyed by the player, who is the one wearing.
- Causes `KEY` and `DEATH` record a key being put on, taken off or dropped.
- EXP goes to the key that earned it; its stat points wait until that key is worn.
