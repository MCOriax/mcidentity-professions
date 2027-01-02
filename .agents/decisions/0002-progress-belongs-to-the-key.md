---
name: Progress belongs to the identity key
description: Why profession data is keyed by identity key and wear records by player.
tags:
  - agents/decision
updated: 2027-01-02
---

# Progress belongs to the identity key

The owner made identity keys own stats and levels, so a traded or dropped key takes its profession with it. `IMCIdentityProfessionsDB` progress and active profession calls take the key UUID. Wear records answer who played how long, so they keep the player UUID.
