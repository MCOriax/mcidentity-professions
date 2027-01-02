---
name: v0.5.0
description: drop_on_death per profession.
---

# 0.5.0

## Added

- Each profession has `drop_on_death` in the database, false by default. When true, a player who dies loses the profession. The level and EXP stay.
- `/profession dropondeath <profession> [true|false]` and the AI tool `mcidentity_set_profession_drop_on_death`, for operators.
- The wear cause `DEATH`.

## Upgrade

- An existing SQL database needs the column: `ALTER TABLE identity_professions ADD COLUMN drop_on_death BOOLEAN NOT NULL DEFAULT FALSE` (SQLite and MySQL accept it too).
- With `database.type: central`, needs server-axum 1.11.0.
