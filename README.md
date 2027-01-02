# MCIdentityProfessions

Professions for [MCIdentity](https://github.com/MCOriax/mcidentity) on SpigotMC, PaperMC and Folia, from one jar. A player wears one profession at a time and keeps its level and EXP.

- `/profession` opens the menu; `/profession wear <profession>`, `unwear`, `check`, `help`. Operators see who wore what and for how long with `/profession usage` and `/profession wearers`. Operators have `/profession set <player> <profession>`.
- Professions are settings in the database: write your own, or install [MCIdentityProfessionExamples](https://github.com/MCOriax/mcidentity-profession-examples).
- 73 EXP actions, profession effects, and a level on MCIdentity's action bar and name tag.
- Storage: SQLite (default), MySQL, PostgreSQL, MongoDB or the MCEngine central server.

A profession and its level belong to the identity key a player wears, so they move with the key. A player without a key has no profession and earns no EXP.

## Install

Put MCIdentityProfessions, [MCIdentity](https://github.com/MCOriax/mcidentity) 10.0.0 or newer and [MCLibs](https://github.com/MCEngine/mclibs) into `plugins/` and restart.

## Build an add-on

Depend on MCIdentityProfessions alone: `depend: [MCIdentityProfessions]` in `plugin.yml`, and

```groovy
dependencies {
    compileOnly 'io.github.mcoriax:mcidentity-professions-bukkit:0.2.0'
}
```

MCIdentity comes with it, so the build needs both package repositories: `MCOriax/mcidentity-professions` and `MCOriax/mcidentity`. The [skills](skills) show each job with a complete example.

## Build from source

```bash
./gradlew build
./gradlew :bukkit:shadowJar
```

## Documentation

See [wiki/INDEX.md](wiki/INDEX.md).

## License

MCIdentityProfessions is open core under the [MCOriax Open Core License](LICENSE).
