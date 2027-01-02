---
name: 2027-01-02 Wear History
description: Wear history, online play time and wearers per profession, 0.4.0.
---

# Wear History

- `profession_wears` replaced `profession_logs`: one row per wear with causes and online seconds.
- `WearClock` adds time at quit, at a change, every 5 minutes and at shutdown.
- Death takes no profession off, so it is no cause.
- `setActiveProfession` called by another plugin reaches the history only if it also calls `recordWear`, else at the next join.
