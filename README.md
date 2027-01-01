---
title: bcMMO
date: 2026-12-21
author: Cameron Badger
tags: [minecraft, fabric, mcmmo, skills, server-side]
---

# bcMMO

A server-side skill-levelling mod for Fabric, in the spirit of mcMMO. Private server use.

- **Target game version**: Minecraft 26.4
- **Install side**: server only — vanilla clients can join unchanged
- **Skills**: twelve — Mining, Woodcutting, Excavation, Herbalism, Fishing, Swords, Axes,
  Archery, Maces, Acrobatics, Alchemy, Smithing
- **Level cap**: none

## Layout

| Path | What it holds |
|---|---|
| `data/skills/*.json` | The single source of truth: every curve, cost and limit |
| `schema/skill.schema.json` | Validates those files and documents every field |
| `tools/balance/index.html` | The tuning page — sliders, curves and the table view |
| `tools/check-pacing.mjs` | Sweeps every skill for dead content and empty early game |
| `tools/measure-rates.mjs` | Turns recorded play statistics into real experience rates |
| `data/measured/raw/` | Vanilla statistics copied from the two servers |
| `data/measured/observed.json` | What those statistics work out to, per player, per skill |
| `docs/SKILL-DESIGN.md` | **The current reference**: every skill, perk and limit |
| `docs/SKILLS.md` | **The player's page**: what each skill unlocks, generated from the data |
| `docs/DESIGN.md` | The earlier curve and format notes, partly superseded |
| `docs/pitch/` | The pitch document: the whole design in one PDF, and the page it is built from |
| `tools/build-pitch.mjs` | Rebuilds that document from the data files, so no figure in it can drift |
| `tools/build-mod.ps1` | Builds the mod: stages it off the share, compiles, copies the jar back |
| `mod/` | The Fabric mod itself: a Gradle project that reads the same skill files |
| `mod/src/main/java/dev/badger/bcmmo/data/` | The skill model and the curve maths, with no Minecraft code in it |
| `mod/src/test/java/.../CurveCheck.java` | Runs that maths on any JDK and prints it for comparison |

## Running the balance workbench

```
python -m http.server 8099
```

Then open `http://localhost:8099/tools/balance/`.

## What an hour means

```
every skill : level 1000 at 400 hours of play, if that skill is your main activity
a split player : levels each skill by the share of those hours it actually got
```

## The curve, in one line

```
level 0 to 1000 : straight climb to the perk's full value, exactly as mcMMO does it
level 1000+     : a slow tail, forever, so nothing is ever capped
```

See `docs/SKILL-DESIGN.md` for the perks, the rules behind them and every hard stop.

## Checking the numbers against real play

```
node tools/check-pacing.mjs     # dead content, empty early game, hard stops
node tools/measure-rates.mjs    # real experience per hour, from recorded statistics
```

Both run from the project root. The second reads the statistics in `data/measured/raw/`
and rewrites `data/measured/observed.json`, which the workbench draws as its
"Measured against assumed" chart.

## Rebuilding the pitch document

```
node tools/build-pitch.mjs
```

Then print `docs/pitch/bcmmo-pitch.html` to PDF with a headless browser:

```
chrome --headless --no-pdf-header-footer --print-to-pdf=docs/pitch/bcmmo-pitch.pdf http://localhost:8099/docs/pitch/bcmmo-pitch.html
```

## Building the mod

The mod lives in `mod/` and is a normal Fabric Loom project. The skill files are copied
into the jar at build time from `data/skills`, so the mod and the workbench can never
disagree about a number.

```
powershell -ExecutionPolicy Bypass -File tools\build-mod.ps1 -Task clean,build
```

The jar lands in `mod/build/libs`.

### Why a script and not just gradlew

Fabric Loom refuses to work in a directory whose path contains a space, and this project
lives on a share whose path has one (`5 - PLAY`). The script copies the Gradle project to
a space-free folder under your user profile, builds it there, and copies the jar back. The
skill files are **not** copied: the build reads them straight from this project through
`-PskillDataDir`, so there is still one source of truth for every number.

It also finds the installed JDK 25 and points the build at it.

### What it is built against

| Piece | Version | Where it came from |
|---|---|---|
| Minecraft | 26.4 | the release this mod targets |
| Fabric Loader | 0.20.1 | `meta.fabricmc.net` |
| Fabric Loom | 1.20-SNAPSHOT | Fabric's own example project |
| Fabric API | 0.169.4+26.4 | the newest Fabric API built for 26.4 |
| Java | **25** | Minecraft 26.x ships Java 25 bytecode |

The mod declares `~26.4`, so Fabric will also let it load on 26.4.1 and any later patch
in the same line. It is compiled against 26.4 itself, so 26.4 is the only version it has
actually been built for.

Java 25 is not optional. Nothing in `mod/` compiles on an older JDK, because Loom has to
read Minecraft's own class files. Yarn mappings no longer exist for 26.x, so the code is
written against Mojang's official names, which is why the game's classes read as
`ServerPlayer` and `Identifier` rather than their old community names.

Three things this version renamed, found the hard way by compiling against it:

| Was | Is now |
|---|---|
| `ResourceLocation` | `Identifier`, and `ResourceKey.location()` is `ResourceKey.identifier()` |
| `source.hasPermission(2)` | `CommandPermissionLevels.LEVEL_GAMEMASTERS.check(source.permissions())` |
| `SharedSuggestionProvider.suggest(...)` | gone; suggestions are built with Brigadier directly |

Weapons are no longer a class each, so the mod decides which skill a hit belongs to by the
item's registered name rather than by testing for a `SwordItem`.

### Checking the maths without Minecraft

Nothing in `dev.badger.bcmmo.data` touches a Minecraft class, so the curve and level maths
can be compiled and run on any recent JDK with only Gson on the classpath. `CurveCheck`
prints the same figures the pacing sweep prints, so the two can be compared line by line.
Every perk value it produces has been checked against `tools/check-pacing.mjs` and agrees
to the last decimal place.

## Status

All twelve skills have data files and the workbench reads them. The mod runs: a singleplayer
world on Minecraft 26.4 loads it, reads all twelve files out of the jar, and prints each
skill's rate at startup.

Where each piece stands. "Confirmed" means it was watched working in a real world, not
that it compiled:

| Behaviour | State |
|---|---|
| Loads and reads all twelve skill files | confirmed |
| `/skills` and `/skills <skill>` report level, progress and perk values | confirmed |
| `/skills set` and `/skills add` change a level and announce it | confirmed |
| Experience awarded for breaking a block | confirmed, payouts matched to the figure |
| Placed blocks paying nothing | confirmed, then switched off on 2026-12-31 at the owner's request |
| Experience awarded for damage dealt | confirmed, but a killing blow paid nothing until 2026-12-27 |
| Experience from falling, brewing, fishing and smithing | built 2026-12-27, not yet seen in game |
| The progress line above the hotbar | confirmed |
| Seven perks: Lifesteal, Disarm, Cripple, Arrow Retrieval, Double Drops, Rhythm, Roll | confirmed in play |
| Six perks: Momentum, Finisher, Critical Strikes, Crush, Dodge, Trailblazer | built, not told apart from an ordinary hit by eye |
| Super Breaker, the first active ability | built, not yet seen in game |
| Vein Miner, and the block sweep behind it | built, not yet seen in game |
| Sever, Ground Pound, Recall, Farmer's Diet | built, not yet seen in game |
| `/skills display on\|off` and `/skills hits on\|off` | built, not yet seen in game |
| The game starting with the mixins in | confirmed 2026-12-27, after one crash and its fix |
| Sounds and particles for every perk, ability, level and unlock | mostly confirmed heard; three were raised on 2026-12-31, see `docs/ISSUES.md` |
| Greater Impact, Stone Fist, Prospector, Spoils, the three Forging perks | built 2026-12-31, not yet seen in game |
| Green Thumb, Row Harvest, Forester, Timber Haul, Ice Fishing | built 2026-12-31, not yet seen in game |
| Archaeology and Treasure Hunter, on one shared treasure table | built 2026-12-31, not yet seen in game |
| Forging Mastery, and taking a spawner with Silk Touch II | built 2026-12-31, not yet seen in game |
| Longer Fuse, which absorbed the five Concoctions milestones | built 2026-12-31, not yet seen in game |
| Reforge, at an anvil | built 2026-12-31, not yet seen in game |
| Tailings, and the `/skills tailings` list behind it | built 2026-12-31, not yet seen in game |
| Blast Mining, lighting TNT at range | built 2026-12-31, not yet seen in game |
| Shake and Magic Hunter, the last two in fishing | built 2026-12-31, not yet seen in game |
| Placed blocks recorded for real, and saved with the chunk | rebuilt 2027-01-01, not yet seen in game |
| Renamed to bcMMO, and four skills rebalanced | 2027-01-01, not yet seen in game |

**All twelve skills can now earn experience from play.** Acrobatics, Alchemy, Fishing and Smithing
could not earn a point until 2026-12-27; each now earns on the figures its own data already carried.

**Every one of the forty-five perks, and all six active abilities, now happen in the game, and
nothing in the mod announces anything it does not do.** The day of 2026-12-31 accounts for
twenty-three of them; the announced-but-empty milestones were worked through in five passes, and
the four perks that had never been built came down to none. Two perks were then taken back out on
1 January 2027 - Disenchant and Understanding the Art - and Leaf Blower, the last set-aside name,
was deleted rather than left announced.

**Reforge happens at an anvil, and needed no new screen.** Disenchant worked the same way and was
taken out again on 1 January 2027; its code is intact and idle, because a perk the data does not
name never fires. A server-side
mod cannot add one, but an anvil already has two input slots, a text box and a price, which turns
out to be enough: the piece goes in the left slot, a reagent in the right, and the enchantment's
own name is typed into the box that would otherwise rename it. An amethyst shard reforges; a plain book used to
disenchant and now does nothing. That combination does nothing at all in a vanilla anvil either, so
no ordinary anvil work is disturbed, and the price goes into the anvil's own cost field, which means the
anvil's own code takes the levels when the result is collected.

**No milestone is a name with nothing behind it any more**, down from twenty-six and with no
exceptions. Leaf Blower was the last one standing, set aside rather than built, and on 1 January
2027 it was deleted outright rather than left on the page.

**Tailings and Blast Mining were the last two in mining, and both are now perks.** Tailings lets a
player name up to five block types as spoil, after which mining one yields nothing at all; the list
is saved with the player file, is off until switched on, and adding a type has to be typed twice,
because nothing in this mod can fetch a voided block back. Blast Mining lights a block of TNT from
up to a hundred blocks away on a crouched right-click with a pickaxe, and softens an explosion only
when it came from TNT that same player lit, because Blast Protection already covers the general
case and a perk that duplicated it would be worth nothing.

**Shake and Magic Hunter were the last two in fishing.** Shake takes whatever a hooked mob is
holding and drops it, in the main hand or the off hand, with no roll and without touching the mob;
Axes already does something close to this, so it was kept only because it is the other way of doing
it rather than a better one - Axes is a chance, in melee, on the main hand alone, and this is
certain, at the length of a cast, and reaches the off hand too. Which slots it reaches is a list in
the skill file, so extending it to armour would take no code at all. Magic Hunter turns a share of
what Treasure Hunter finds into a randomly enchanted book instead of a table item; instead, not as
well, so a fifth of finds becoming books also means a fifth fewer rolls on the relic tier.

**Two things were dropped rather than built, because the game already does them or cannot.** Safe
Landing promised that a mace slam cancels the slammer's own fall damage, and the game has done
exactly that since the mace shipped - read out of the 26.4 jar rather than assumed. Leaf Blower
needed instant block-breaking, which is decided by the client; a server can only reach it by
granting a Haste level that would make deepslate instant too, so it was set aside and then deleted
outright on 1 January 2027.

**Two mcMMO ideas were replaced rather than copied.** The five Concoctions ranks wanted brewing
ingredients the game does not accept, which would have meant rewriting what a brewing stand will
take; they became the five steps of Longer Fuse instead, which reaches the same place - potions a
vanilla brewer cannot make - through the component the game already has for it. And the eight
Archaeology and Treasure Hunter ranks gated which tier of a treasure table was reachable; the
tiers here carry weights instead, which says the same thing more honestly, so the level buys how
often you find anything rather than what you are allowed to find.

Two perks were **dropped on 2026-12-26** instead of built, because a server cannot do them:
**Ore Sense**, which has to draw an outline on the client, and **Steady Aim**, because the bow's
draw is timed by the client. This mod is server-side only, so both are gone from the skill data.

**The six abilities share one engine.** Arming, the window and the cooldown behave identically for
all of them, so only what happens during the window is written per ability: Super Breaker and Giga
Drill Breaker are one class granting Haste at the level the data names, Serrated Strikes and Skull
Splitter are one class passing part of a blow to whatever stands nearby, and Tree Feller stands on
the same block sweep as Vein Miner. An axe arms both Tree Feller and Skull Splitter, and whichever
the player does first takes it.

**Seven perks are the mod's first mixins**, which is code injected into the game's own methods
rather than a published event: Silent Step, Soft Boots, Template Saver, Mending Efficiency,
Catalysis and Stable Mixture. The mod had never needed one before, and these six perks cannot be
reached any other way. The config is deliberately set to fail loudly, so a moved injection point
stops the game rather than quietly doing nothing; `docs/TESTING.md` section 5b says what to watch
on the first launch after this change.

Seven perks have been seen working in play. The six that reshape a hit could not be told apart
from an ordinary blow by eye, which is what the design asked for but is not the same as being
confirmed, so **`/skills hits on`** now prints one line per hit naming every perk that was
considered, the chance it was rolled against, what it decided and what landed. That turns "it
might be rare" into a number. Super Breaker and Trailblazer's new top rank have not been looked at yet.
`docs/TESTING.md` is the list of what to check, in order, with what should happen and what would
mean something is wrong.

The four gathering skills paced far faster than the recorded data assumed once a beacon was
involved: mining came in at one to two minutes a level against an intended twenty-four,
because every payout is per block and a beacon raises blocks per second. All four have been
reset against each other by hand, with mining as the reference:

| Skill | A level costs | Was | Share of mining |
|---|---|---|---|
| Mining | 90,000 | 17,000 | 100% |
| Excavation | 67,500 | 15,840 | 75% |
| Woodcutting | 40,000 | 20,000 | 44% |
| Herbalism | 30,880 | 15,440 | 34% |

Excavation sits lower than mining because digging is pure volume, with no ore seam to lift a
session. Woodcutting and herbalism sit lower again because both are farm skills and farms are
meant to be rewarded here. Levels already banked fall wherever a cost rose: experience is
stored as a total and the level is derived from it, so nothing was lost but a level buys less.
Section 11 of `docs/SKILL-DESIGN.md` has the arithmetic and the reasoning.

**All four block skills now count blocks the player placed**, in every case. Woodcutting
and herbalism were always meant to, because a tree farm and a replanted crop are how this
server is meant to be played; mining and excavation were switched over on 31 December 2026
at the server owner's request, since the distinction was not worth the bookkeeping and their
pacing is held by their experience cost instead. Common logs were deliberately left without
a fade, so a tree farm is currently the fastest woodcutting in the game.

The machinery for refusing a placed block is still there, and as of 1 January 2027 it finally
works properly: the mark comes from the game's own placement code rather than a guess, is
saved with the chunk rather than forgotten on restart, and unloads with the chunk rather than
sitting in memory for the life of the server. **Nothing currently switches it on.** Turning
`natural_blocks_only` back on for a skill is a one-word change in that skill's file, and the
machinery under it is now worth trusting.

Progress between milestones used to be invisible, which in Mining means 250 silent levels
between Tailings and Stone Fist. A line above the hotbar now shows the skill, its level and
how far through the level the player is, for as long as they keep working and a few seconds
after. One skill holds that line at a time, so breaking stone into dirt into grass does not
make it flicker between three skills; the others earn in full while they wait their turn.
Section 10 of `docs/SKILL-DESIGN.md` has the timings and the reasoning.

Pacing is calibrated against about 1,750 hours of recorded play across two servers.
Hours mean **total time played**: every skill reaches level 1000 at four hundred hours
for a player whose main activity it is, and anything they do less of levels proportionally
slower. Eight of the twelve rates are derived from the statistics; the other four are
stated assumptions, marked `rate_basis: assumed` in their files. See section 7 of
`docs/SKILL-DESIGN.md`.

## Licence

bcMMO is released under the **GNU General Public License, version 3** — the full text is in
[`LICENSE`](LICENSE), byte-identical to the copy mcMMO itself ships.

Copyright (C) 2026-2027 Cameron Badger.

This program is free software: you can redistribute it and/or modify it under the terms of
version 3 of the GNU General Public License as published by the Free Software Foundation.
It is distributed in the hope that it
will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for
more details. You should have received a copy of the GNU General Public License along with
this program. If not, see <https://www.gnu.org/licenses/>.

### What this is, and is not

**No mcMMO source code is in this repository.** mcMMO is a Bukkit/Spigot plugin; nothing in
its codebase would compile against Fabric, and none of it was copied. Every line here was
written from scratch against Mojang's own names for Minecraft 26.4.

What *is* taken from mcMMO is its design: the skill list, the perk names, many of the
percentages and the level thresholds they trigger at, read from mcMMO's published
documentation. Game mechanics and numeric values are not themselves copyrightable, so GPL-3.0
here is a **deliberate choice to match the project this one is modelled on**, not an
obligation inherited from copied code. It is the honest licence for work that owes its shape
to somebody else's, and it keeps the door open to sharing the source with anyone who plays on
the server.

mcMMO itself is copyright its own authors and is available under GPL-3.0 at
<https://github.com/mcMMO-Dev/mcMMO>. This project is not affiliated with or endorsed by the
mcMMO developers.
