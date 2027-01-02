---
name: v0.4.0
description: Wear history with cause, online play time and wearers per profession.
---

# 0.4.0

## Added

- Every time a profession is worn is stored: who, when, why, when it ended, what replaced it, and the online time spent wearing it.
- `/profession usage [player]` and `/profession wearers <profession>`, for operators.
- The AI tool `mcidentity_get_profession_usage`, for operators.

## Changed

- `logAction` and `ActionType` are replaced by `recordWear` and `WearCause`.
- The table `profession_wears` replaces `profession_logs`. The old table is not read and can be dropped.
- With `database.type: central`, needs server-axum 1.10.0.
