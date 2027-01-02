# Installation

1. Put MCIdentityProfessions, MCIdentity 10.0.0 or newer and MCLibs into `plugins/`.
2. Restart the server.

SQLite needs no setup. Other storage is chosen with the settings `database.*` and `central_server.*`, such as `/mclibs settings set MCIdentityProfessions database.type mysql`.

## Upgrading from MCIdentity 8

The tables keep their names.

- MySQL, PostgreSQL, MongoDB or central: give MCIdentityProfessions the same database settings as MCIdentity.
- SQLite: with the server stopped, copy `plugins/MCIdentity/mcidentity.db` to `plugins/MCIdentityProfessions/mcidentityprofessions.db`.
- Move your `professions.*` settings and `profession_swap_cooldown` to MCIdentityProfessions.
- Permissions that let a player wear a profession are unchanged. The command permissions are now under `mcoriax.mcidentity.professions.command.`.
