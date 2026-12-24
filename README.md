# Disabled Spawns

Stops chosen mobs from spawning, for modpack and server authors. Write a few rules, and the mobs you name stop spawning: everywhere, or only in some dimensions or biomes, or for some spawn reasons.

- Name mobs by id, by mod (`somemod:*`) or by tag (`#minecraft:raiders`).
- Limit a rule to dimensions, to biomes or biome tags, and to spawn reasons such as natural, world generation, structures, spawners, patrols and spawn eggs.
- Operators can still `/summon` by default.
- Mobs from before the rule was added are removed when they load.
- Natural spawns are stopped before the mob is set up, so they cost almost nothing.
- Can log every stopped spawn, to test your rules.
- `/reload` picks up changes to the file.
- Server-side only: players do not need it. It also works in singleplayer. No other mods needed.

This source builds the NeoForge and Fabric jars for Minecraft 26.4.1.

## How it works

The game asks whether a natural or spawner mob may spawn before it sets the mob up, and the mod answers no when a rule matches. Every other spawn is stopped at the moment the mob would be added to the world, or to a chunk that is being generated.

`/summon` still says "Summoned new ..." when a rule has stopped the mob. Turn on `logBlocked` to see what happened.

## Config

Edit `config/disabledspawns.json`, then run `/reload` or restart. The mod writes the file, with no rules in it, the first time it runs.

```json
{
  "rules": [
    { "mobs": ["minecraft:phantom"] },
    { "mobs": ["#minecraft:raiders"], "reasons": ["patrol", "event"] },
    { "mobs": ["minecraft:drowned"], "biomes": ["#minecraft:is_river"] },
    { "mobs": ["somemod:*"], "dimensions": ["minecraft:the_nether"] }
  ],
  "logBlocked": false
}
```

| Option | Default | What it does |
| --- | --- | --- |
| `rules` | `[]` | The rules. A mob is stopped when any rule matches it. |
| `logBlocked` | `false` | Writes every stopped spawn to the log, with the mob, reason, position and dimension. |

Each rule can have:

| Field | Default | What it does |
| --- | --- | --- |
| `mobs` | required | Which mobs: ids (`minecraft:phantom`), everything from a mod (`somemod:*`) or entity type tags (`#minecraft:raiders`). An id without a mod name means `minecraft:`. |
| `dimensions` | all | Only in these dimensions: ids (`minecraft:the_nether`) or `somemod:*`. |
| `biomes` | all | Only in these biomes: ids, `somemod:*` or biome tags (`#minecraft:is_ocean`). |
| `reasons` | all except `command` | Only for these spawn reasons. `"all"` also blocks `/summon`. |
| `removeExisting` | `true` | Removes matching mobs that were already in the world, when they next load. Only used by rules without `reasons`, because the game does not save why a mob spawned. |

An entry the mod cannot use is skipped with a warning in the log. If the file is not valid JSON, or is over 1 MB, the log says so and nothing is blocked until it is fixed.

A mob that a rule names but lets through, such as a summoned one, gets the entity tag `disabledspawns.allowed`. That tag keeps it from being removed when it loads again.

### Things to know

- `somemod:*` matches everything the mod adds as an entity, not only mobs: projectiles, vehicles and so on. `minecraft:*` without `reasons` also stops dropped items. Use a tag or list the ids if you only want the mobs.
- A mob that goes through a portal is added to the new dimension as a new spawn with the reason `other`. A rule that includes `other` stops it there, even if the mob was summoned.

### Spawn reasons

`natural`, `chunk_generation`, `structure`, `spawner`, `trial_spawner`, `patrol`, `event`, `reinforcement`, `jockey`, `mob_summoned`, `breeding`, `conversion`, `triggered`, `bucket`, `spawn_egg`, `dispenser`, `command`, `load`, `dimension_travel` and `other`.

These are the game's own names, except `spawn_egg`, which the game calls `spawn_item_use` (that name works too), and `other`, which covers every spawn where the game does not pass the reason on. In 26.4.1 that includes bred animals, mobs that change dimension, some conversions (a zombie turning into a drowned), some triggered spawns (built golems, the Wither, chicks from thrown eggs), `/summon` with NBT, and some modded spawns. The game never passes on `breeding`, `load` or `dimension_travel` for its own mobs, so use `other` for those.

## Building

Needs JDK 25. The Minecraft and NeoForge versions are set in `gradle.properties`, the Fabric ones in `ports/26.4.1-fabric/gradle.properties`.

    ./gradlew build
    ./gradlew -p ports/26.4.1-fabric build

The first command writes the NeoForge jar to `build/libs`, the second the Fabric jar to `ports/26.4.1-fabric/build/libs`.
