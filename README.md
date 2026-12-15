<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmSkills: skills that level as you play" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-skills/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-skills%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-skills/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-skills/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmSkills** gives players skills that level as they play: mining, excavation, woodcutting, farming, fishing,
combat, archery, defence, agility, alchemy and enchanting ship as examples. Levels pay stat points, open
abilities and can drop loot, while an anti-farm layer keeps repeated work from paying in full forever. Every
skill, source, ability, stat, window and line a player reads is a plain file, in seven languages.

One jar, nothing else required. PlaceholderAPI, an economy and the claim plugins are used when present.

**[Download](https://github.com/UXPLIMA/uxm-skills/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmskills)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-skills/issues)**

## What it does

### Every skill in one window

<img src="docs/images/menu.jpg" alt="The skills window with eleven skills, defence hovered: level 1 of 100, progress into this level and the multiplier" width="100%">

`/skills` shows every skill with its level, how far into the next one the player is, and the multiplier they
earn at. Each skill also has its own command, such as `/mining`, and a right click shows the top players.
A skill is a file under `skills/`: its icon, its curve, the sources that feed it and the abilities it opens.

### A track to climb

<img src="docs/images/track.jpg" alt="The mining level track: fourteen levels reached in green, level 15 hovered with its cost and the stats it pays" width="100%">

Every level shows what it costs and what it pays: points in six stats, such as fortune and endurance, and
abilities from double drops and auto replanting to critical strikes, life steal and soft landings, 28 in all.
With points turned on, players buy abilities and can refund them, and a specialisation can limit how many
skills a player earns in at once.

### Fair to grind

Sources pay for breaking, collecting, killing, fishing, brewing, enchanting, moving and more. A placed block
pays nothing when broken, and work repeated in one place pays less and less. Permission multipliers and
scheduled boosts are a file, and progress is kept in SQLite or a shared MySQL, MariaDB or PostgreSQL database.

## Install

Download `uxmSkills-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-skills/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmskills).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0
