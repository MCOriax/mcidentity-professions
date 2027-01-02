---
name: Profession Tools
description: Release 0.6.0, the AI creates, reads, edits and deletes professions, which counts at once.
tags:
  - agents/history
date: 2027-01-02
---

# Profession Tools

- `ProfessionEntries` hands the `professions` settings to the AI with `EntryTools` of MCLibs 0.18.0.
- `MCIdentityProfessionsProvider.saveProfession` and `removeProfession` change the professions at run time. The base profession stays.
- `ProfessionConfigLoader` also takes the EXP actions in a block `exp_actions`, which the AI uses.
