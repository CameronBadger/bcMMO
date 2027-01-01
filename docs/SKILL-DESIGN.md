---
title: bcMMO Skill Design
date: 2026-12-23
author: Cameron Badger
tags: [minecraft, fabric, mcmmo, skills, perks, balance]
---

# Skill Design

The settled perk list for all twelve skills, and the rules used to choose them.
Companion to `DESIGN.md`, which covers curves, pacing and the data format.

## 1. The server this is for

A long-running private server among friends. Endgame equipment is already standard,
materials are effectively unlimited, and farms exist. **Time is the only scarce
resource, with vanilla experience levels a distant second.**

Three consequences drive every decision below:

- Yield perks (double drops, extra materials, durability saved) are worthless here.
- Damage perks are near-worthless, because existing gear already one-shots most things.
- The real rewards are deleted chores, new verbs, and collectibles.

## 2. The three rules

**Rule one — no duplication.** A perk is rejected if an enchantment, a potion, or another
weapon already does it. This killed Quiver (Infinity), Hunter's Mark (spectral arrows),
Volley (Multishot), Piercing Draw (Piercing), Fletcher (tipped arrows), Master Angler
(Lure), Field Repair (Mending), and the entire **Diving** skill, whose every idea was
already Respiration, Depth Strider or Conduit Power.

The rule also applies to *how a thing is obtained*, not only what it does. This is why
Sever excludes the five mob heads a charged creeper already drops.

**Rule two — hard stops are correctness, not balance.** A limit exists only where exceeding
it makes the game misbehave. Each one carries a written reason. See section 8.

**Rule three — never make it a chance when materials are free.** A percentage chance to get
a good result is meaningless when the player can craft a thousand attempts. Where the
reward is a crafted object, the bonus is guaranteed at a level instead. Where the reward is
a saved consumable, an asymptotic chance is correct, because a probability genuinely cannot
pass one hundred percent.

## 3. The curve

Copied from mcMMO below the knee, uncapped above it:

```
level 0 → 1000 :  straight line to the perk's full value   (identical to mcMMO)
level 1000+    :  +5% per 1000 levels                      (mcMMO's own Mother Lode pace)
```

mcMMO's own experience rates are kept. Level 1000 is deliberately hundreds of hours.

### Sources that fade, and sources that never pay

Two different things used to share one field in the data. They are now kept apart, because
they behave nothing alike.

**Fading sources** pay less as the skill grows. The curve is

```
share still counted = 1 / (1 + level / half_value_at_level)
```

so a source is worth exactly half at the level named in the data, a third at twice that
level, and never quite nothing. This is what pushes a miner off plain stone and a fighter
off farmed zombies.

**Denied sources** pay nothing at all, whatever the level. These are anti-exploit rules
rather than balance curves: a drop chamber, a pearl in hand, a boat taking the fall, an
almost-undamaged item repaired again. Each one carries its reason in the data.

They were separated after the first pass at the mod tried to read four of these refusals
as "halves at level 1", which is arithmetic nonsense dressed as a rule.

## 4. The twelve skills

Every perk below is settled. Nothing is left open.

### Mining
- **Vein Miner** — one swing takes the whole connected ore vein
- **Tailings** — up to five declared spoil blocks yield nothing at all, so the pack never fills
  with stone; off until switched on, because a voided block cannot be recovered
- **Stone Fist** — break stone-tier blocks bare-handed, with drops, **deliberately slower
  than a pickaxe**; the point is no tool swap and no durability while shaping a build
- **Super Breaker** (active, mcMMO) — speed burst only, triple drops removed
- **Blast Mining** (active, mcMMO) — eight ranks, detonate TNT at range

**Ore Sense dropped** on 2026-12-26: outlining ore through stone has to be drawn by the client,
and this mod is server-side only.

### Woodcutting
- **Timber Haul** — felled logs land in your pack, no dropped items to chase
- **Forester** — a felled tree replants itself from its own saplings
- **Tree Feller** (active, mcMMO) — block budget scales with level instead of a flat setting
- **Rhythm** — breaking a log grants a short Haste buff, four ranks: Haste I to IV

> Rhythm's top rank is the point of it. A log is hardness 2.0, so instant breaking needs a
> mining speed of 60. Tool base speeds are diamond 8, netherite 9. An Efficiency V diamond
> axe reaches 34 and a netherite axe 35; Haste III takes those to 54 and 56, and only
> Haste IV reaches 61 and 63. Haste IV cannot be obtained in vanilla, where a beacon tops
> out at Haste II, so the last rank is a genuine new capability.

### Excavation
- **Archaeology** (mcMMO) — eight ranks, with the treasure table rewritten (section 5)
- **Giga Drill Breaker** (active, mcMMO) — unchanged

Nothing added. The treasure table is where the value is.

### Herbalism
- **Double Drops** (mcMMO) — kept, because several plants genuinely cannot be farmed
- **Green Thumb** (mcMMO) — four ranks of auto-replanting
- **Farmer's Diet** (mcMMO) — five ranks, food restores more hunger
- **Green Terra** (active, mcMMO) — unchanged
- **Row Harvest** — one break harvests a whole row of crops

### Fishing
- **Treasure Hunter** (mcMMO) — eight ranks of loot
- **Magic Hunter** (mcMMO) — enchanted books in the pool
- **Ice Fishing** (mcMMO) — melts a hole to fish in frozen biomes
- **Shake** (mcMMO) — pull a held item off a mob in water

Master Angler cut: it is the Lure enchantment. Angler's Pull cut: it is the grapple already
rejected for Archery.

### Swords
- **Serrated Strikes** (active, mcMMO) — unchanged
- **Lifesteal** — a share of damage dealt returns as health
- **Finisher** — mobs below a health threshold die in one hit
- **Sever** — mob heads drop far more often (details below)
- **Momentum** — an unbroken hit streak adds a little flat sword damage; a hit taken resets it

Rupture, Stab, Counter Attack, Limit Break and Riposte all dropped. Riposte died because
swords cannot block in this version, making it secretly a shield perk.

**Sever in detail.** It exists to generate collectibles, not materials, and it is designed
around the Vanilla Tweaks mob-heads datapack.

- Excluded entirely: creeper, zombie, skeleton, wither skeleton and piglin heads, all
  already obtainable with a charged creeper.
- Boosted: everything else in the long tail, which nobody can farm.
- Do not modify loot tables. Roll separately on death and spawn the head, so it works with
  or without the datapack.
- Skip the roll if a head already dropped, or the two systems double up.

### Axes
- **Critical Strikes** (mcMMO) — to 37.5% at level 1000
- **Greater Impact** (mcMMO) — flat 25% against unarmoured targets
- **Disarm** — knock a held item off a **mob**, not a player; taking a bow off a skeleton or
  a crossbow off a pillager is a real tool, and vanilla axes already disable shields
- **Skull Splitter** (active, mcMMO) — plus a knockback shockwave on cleave

Axe Mastery, Armor Impact and Limit Break dropped.

### Archery
- **Arrow Retrieval** (mcMMO) — recover spent arrows
- **Recall** — fired arrows return to you, tipped and spectral arrows included, which
  Infinity cannot do

No active ability, matching mcMMO. Grapple, Weak Point and Arrow Storm rejected. **Steady Aim
dropped** on 2026-12-26: the bow's draw is timed by the client, and this mod is server-side only.

### Maces
- **Crush** (mcMMO, modified) — a small **percentage** damage bonus, not a flat one
- **Cripple** (mcMMO) — chance of slowness on hit
- **Ground Pound** — the slam shockwave radius grows with level
- **Safe Landing** — a mace slam cancels your own fall damage

### Acrobatics
- **Roll / Graceful Roll** (mcMMO) — chance to cancel fall damage, reaching 100% at level 1000.
  It is **not** fall immunity: a normal Roll negates at most 7 HP, and sneaking doubles both
  the chance and the cap, to 14 HP. Anything above that still hurts.
- **Dodge** (mcMMO) — chance to halve an incoming hit, 0% to **20%** at level 1000, and it
  never procs when the halved damage would still kill you
- **Silent Step** — reduces **hearing**: sculk sensors, vibrations, footfall reactions
- **Soft Boots** — reduces **sight**: the radius at which a mob spots you, plus no trampled crops
- **Trailblazer** — movement speed on dirt path blocks, scaling with level, reaching Speed IV

Ledge Grab and Wall Kick rejected.

### Alchemy
- **Catalysis** (mcMMO) — brewing up to four times faster
- **Concoctions** (mcMMO) — eight ranks of non-vanilla potions
- **Longer Fuse** — potion durations beyond the vanilla maximum
- **Stable Mixture** — splash potions lose no strength at range

Batch Brewing cut: more potions is a yield perk in disguise.

### Smithing
Repair and Smithing are **merged into one skill**. Its job: everything you make, mend and
improve. Its identity: gear you make yourself beats gear you trade for.

- **Forging** — crafted equipment gains +1 to three enchantments, past their natural maximum
- **Template Saver** — asymptotic chance to keep a smithing template on use
- **Mending Efficiency** — each experience orb Mending consumes restores more durability
- **Reforge** — reroll one enchantment's level at a price (details below)

Repair Mastery, Super Repair, Arcane Forging, Scrap Collector, Fuel Efficiency and Second
Smelt all dropped. Arcane Forging is worse than useless: even at rank 8, level 1000, it
keeps only 60% of an item's enchantments per repair, so Mending beats it outright.

**Forging in detail.** The bonus applies at the moment of crafting and cannot be retrofitted,
which is the entire incentive. It is guaranteed, not a chance, by rule three.

| Unlock | Grants |
|---|---|
| Level 100 | +1 Unbreaking on anything you craft |
| Level 400 | +1 Efficiency on crafted tools |
| Level 800 | +1 Protection on crafted armour |

Only those three enchantments, and deliberately no damage ones.

The Efficiency step lands on a precise and satisfying threshold. Instant-breaking stone
needs a mining speed of 45. A diamond pickaxe with Efficiency V reaches 34 and netherite
35; with Efficiency VI, diamond reaches exactly 45 and netherite 46. **A crafted pickaxe
instant-breaks stone and a traded one never can.** The diamond case sits exactly on the
line and wants testing in game.

Four implementation catches:

1. Vanilla anvil logic clamps every enchantment to its natural maximum, so the bonus must be
   stored apart from the enchantment and reapplied after any anvil operation.
2. The tooltip must read Efficiency VI, or nobody will believe it is there.
3. It must survive Mending and repair, or the first durability tick undoes it.
4. Existing kit gains nothing. This is correct, and worth saying before anyone asks.

**Template Saver in detail.**

```
save chance = 100% × level / (level + 300)
```

Level 300 gives 50%, level 900 gives 75%, level 2700 gives 90%, and it never quite reaches
certainty. A ceiling is wrong for an open-ended bonus and right for a probability.

**Reforge in detail.** This is new work, not an mcMMO feature.

1. Stand at an anvil holding an enchanted item and pick one enchantment on it.
2. Pay experience levels, roughly three times the level being attempted, so Efficiency IV
   to V costs fifteen.
3. That one enchantment rerolls: it rises by one, holds, or falls by one. Nothing else on
   the item is touched.
4. Skill level sets the odds.

| Smithing level | Rises | Holds | Falls |
|---|---|---|---|
| 1 | 20% | 40% | 40% |
| 500 | 45% | 40% | 15% |
| 1000 | 60% | 35% | 5% |

It never exceeds an enchantment's natural maximum, and never destroys the enchantment. The
worst outcome is a lost level and the experience spent. The point is the sink: it consumes
the one currency that is still scarce, and guarantees nothing.

**Disenchant** was its mirror and was built, then taken out again on 1 January 2027 at the
server owner's request, along with Understanding the Art. The machinery for both is still in the
code and does nothing, because both read their figures from this file and a perk the file does not
name never fires. Putting either back is a data change, not a code change.

### Experience for Smithing

Smithing levels from **deliberate anvil and smithing-table work**, because every one of those
actions already costs something real.

| Action | Relative value |
|---|---|
| Netherite upgrade | highest |
| Applying an armour trim | high |
| Combining two enchanted items or a book | medium |
| Repairing on an anvil | scales with durability actually restored |
| Smelting | low, the mcMMO Smelting source |

Crafting does **not** grant experience, because infinite materials would mean crafting ten
thousand pickaxes. Repairing an almost-undamaged item must pay almost nothing, or a single
item becomes a repair treadmill.

### Dropped skills

| Skill | Reason |
|---|---|
| Diving | Every idea was already Respiration, Depth Strider or Conduit Power |
| Unarmed | Reduced to two perks; Disarm moved to Axes, Stone Fist to Mining |
| Repair | Merged into Smithing, since both lived at an anvil |

## 5. The treasure table

Excavation's Archaeology drops are fully configurable. The default table is mostly junk and
should be replaced.

| Tier | Contents | Odds each |
|---|---|---|
| Collectible | The 22 pottery sherds | ~0.05% |
| Trophy | The 16 armour trim templates | ~0.01% |
| Trophy | Flow and Guster sherds, Bolt trim | rarer still |
| Trophy | Heart of the Sea | unchanged from mcMMO |

- Source blocks match origin: sherds from sand and gravel, trims from soil suiting their biome.
- A trim is a one-time unlock, because finding one allows infinite duplication with diamonds.
- Silence, Ward and Wayfinder stay ancient-city-only if the deep dark should keep its draw.
- Delete the junk rows entirely: sticks, feathers, gunpowder, bones, string, cobweb.

This makes mcMMO's Archaeology converge on vanilla's own archaeology, which is brushing
suspicious sand for exactly these two things.

## 6. Pacing, checked

`tools/check-pacing.mjs` sweeps every skill file and reports problems. Run it from the
project root with `node tools/check-pacing.mjs`. It checks four things: whether any skill
climbs far faster or slower than the rest, whether a perk is still near-worthless after
250 hours, whether a skill has nothing happening in its early game, and when each hard
stop is actually reached.

Its first run found three skills with no events at all in their first hundred hours, which
is the worst failure this design can have: on mcMMO's slow pacing the percentages are tiny
early, so the opening hours are carried entirely by things unlocking.

The fix was to let a scaling perk also carry an `unlocked_at` level, so it is an event as
well as a curve. Every skill now has something happen inside its first sixty hours.

The three pacing bands this section originally set out were replaced by the measurement
in section 7. Every skill now reaches level 1000 at four hundred hours of focused play,
and the differences between skills come from how much of their time players really give
them, which is measured rather than invented. The first event in every skill falls within
the first forty hours.

One note the check raises and that is fine: most hard stops are only reached after many
thousands of hours. They are correctness guardrails, not balance levers, so never firing
is the expected outcome.

## 7. Measured against real play

The pacing above was, until now, circular. Each skill's cost per level was set equal to an
assumed experience-per-hour multiplied by an intended time to reach level 1000, so asking
the workbench how long level 1000 takes only returned the figure that had been typed in.
The experience tables played no part in it.

Real statistics now break that circle. Minecraft records, per player, every block broken,
every mob killed, the damage dealt and the total time played. Those records were copied
from the two servers into `data/measured/raw/`, and `tools/measure-rates.mjs` turns them
into real experience-per-hour figures using the same tables the mod will use.

| Skill | Assumed | Measured, 1480 hours | Ratio |
|---|---|---|---|
| Mining | 30,000 | 30,795 | 1.03x |
| Excavation | 50,000 | 10,887 | 0.22x |
| Axes | 20,000 | 3,066 | 0.15x |
| Swords | 20,000 | 2,581 | 0.13x |
| Smithing | 5,000 | 448 | 0.09x |
| Woodcutting | 72,000 | 4,346 | 0.06x |
| Herbalism | 40,000 | 734 | 0.02x |
| Alchemy | 6,000 | 116 | 0.02x |
| Archery | 15,000 | 157 | 0.01x |
| Fishing | 8,000 | 5 | 0.00x |

Mining landing within three percent of the assumption is luck, not vindication. The real
finding is the definition underneath: an assumed rate is what a player earns while doing
nothing but that skill, whereas the model treats the hours axis as total time played. A
player spends their hours on one or two activities, so every other skill earns a fraction
of its assumed rate. Mining matches only because this player mined almost continuously.

### The decision, and what it changed

**Hours mean total time played.** Every skill now reaches level 1000 at four hundred hours
of play for someone whose main activity it is. A player who splits their time levels
proportionally slower in everything they are not concentrating on, which is correct and is
now visible rather than hidden.

That made the rates themselves answerable. A focused rate is what a player earns per hour
of total play while the skill is their main activity, and eight of the twelve are now
derived from the recorded statistics rather than guessed.

| Skill | Cost per level, before | After | Basis |
|---|---|---|---|
| Mining | 12,000 | 17,000 | measured: 725 blocks an hour at 42.5 xp each |
| Woodcutting | 28,800 | 20,000 | measured value per log, assumed 600 logs an hour |
| Excavation | 20,000 | 15,840 | measured: 275 blocks an hour at 39.6 xp each |
| Herbalism | 16,000 | 15,440 | measured value per crop, assumed 1,000 an hour |
| Swords, Axes | 10,000 | 2,320 | measured: 465 damage points an hour |
| Archery | 7,500 | 2,720 | the same damage rate at archery's value per point |
| Maces | 7,500 | 1,960 | the same damage rate at the mace's value per point |
| Fishing | 4,800 | 32,000 | assumed 100 catches an hour; nobody fishes |
| Alchemy | 3,600 | 4,800 | assumed 40 effect potions an hour |
| Smithing | 3,000 | 2,800 | assumed 10 anvil operations an hour |
| Acrobatics | 3,600 | 2,400 | assumed 10 health points of fall damage an hour |

The combat skills moved furthest, and in the direction nobody expected: they were four
times too expensive. A real fighter deals about 465 damage points an hour of total play,
not the 1,667 the old rate implied.

Every file now carries `rate_basis`, either `measured` or `assumed`, so the guesses stay
visible as guesses.

### Where the recorded players land

`node tools/measure-rates.mjs` prints this, and the workbench draws the same players as
dots on the pacing curve.

| Player | Hours | Mining | Excav. | Axes | Swords | Wood | Smith | Herb |
|---|---|---|---|---|---|---|---|---|
| Player 10, Survival 1 | 1,480 | 507 | 239 | 1,956 | 1,647 | 152 | 237 | 43 |
| Player 6, Perpetual | 152 | 41 | 17 | 180 | 199 | 17 | 72 | 14 |
| Player 10, Perpetual | 92 | 44 | 12 | 76 | 56 | 10 | 19 | 7 |

The names are gone and the numbers are not: real accounts were replaced with stable
labels on 1 January 2027, before this repository was published, and every statistic
behind these rows is untouched. A player in both worlds keeps one number in both, which
is why Player 10 appears twice.

This is the shape the design wanted and never had. Fourteen hundred hours of real play
passes level 1000 in exactly two skills, the two this player actually fought with, and
leaves visible room in the other ten. A hundred and fifty hours leaves a player in the low
hundreds where they concentrated and the tens everywhere else. Nobody is maxed and nobody
is stuck at zero.

These figures are recomputed by `node tools/measure-rates.mjs` every time the skill files
change, and the rows above were last refreshed on 1 January 2027. They moved a long way
when mining, excavation and woodcutting were retuned on 31 December: the veteran's mining
read 2,682 under the old values and reads 507 under the doubled cost, which is the
rebalance doing exactly what it was asked to do.


Three further things the measurement showed, all of which matter more than the rates:

- **Farms dominate the kill counts.** One player recorded 2.8 million mob kills but dealt
  only 653,000 points of damage, because raid and mob farms killed the rest. Experience
  must come from damage the player actually dealt, which is what the tool measures and
  what the data files already specify.
- **Fishing is effectively unplayed.** Ten fish in fourteen hundred hours. A skill whose
  whole reward is treasure, on a server where nobody fishes, is dead content before it
  ships.
- **Acrobatics cannot be measured this way.** The game records distance fallen but not
  damage taken from falling, so no honest rate can be derived from these files.

The weapon split is the weakest part of the measurement: recorded axe use counts chopping
as well as fighting, so Axes is an upper bound and Swords a matching lower bound. Alchemy
and Smithing count how often a station was opened, not how many brews or upgrades were
finished, so both are upper bounds too.

## 8. Hard stops

| Perk | Stop | Reason |
|---|---|---|
| Dodge | Halves damage, never avoids, as mcMMO | Keeps combat real at any level |
| Silent Step / Soft Boots | Mobs always notice within 4 blocks | Otherwise you walk through a zombie's face untouched |
| Silent Step / Soft Boots | No effect on the Warden | The deep dark must stay frightening |
| Trailblazer | Double movement speed | Past this the world cannot load chunks fast enough and you rubber-band |
| Tree Feller | 400 blocks | Beyond this the server visibly stalls |
| Vein Miner | To be set | Same stall risk as Tree Feller |
| Reforge | An enchantment's natural maximum | Unsafe levels break balance outright |
| Forging | +1 only, on three named enchantments | The deliberate, accepted exception to the line above |

## 9. Still to check in game

- Whether a diamond pickaxe at Efficiency VI, speed exactly 45, genuinely instant-breaks
  stone or falls one point short of the check.
- Whether Feather Falling already prevents crop trampling in this version. The number of mods
  that exist purely to add it suggests vanilla does not, but it was not confirmed.
- The exact detection attribute to modify for Silent Step and Soft Boots.
- Whether Haste IV applied as a status effect reaches speed 61 in practice, or whether a
  temporary Efficiency buff is the better mechanism, as mcMMO uses for Super Breaker.
- Whether the vanilla item tags name swords, axes, bows and the mace in this version. The mod
  currently decides which weapon dealt a hit by matching the item's registered name, because
  recent versions describe a weapon with data components rather than a class per weapon.
- ~~How to record a placed block properly.~~ **Done on 1 January 2027, and no longer a
  question.** There is still no "a block was placed" event in Fabric, so the mark is now written
  from inside the game's own placement code, which already knows whether a block went in; it is
  stored on the chunk it belongs to, which saves and loads with that chunk. **Natural blocks
  only** would now mean what this document always said it meant - but no skill asks for it any
  more, all four having been switched over on 31 December 2026, so the machinery is correct and
  idle. Turning it back on for a skill is a one-word change in that skill's file. Not yet seen
  working in game.

## 10. Showing progress

Built. The rules below are what the code does, not a proposal.

### The gap it exists to close

Levelling works and `/skills` reports it, but a player who is not typing commands sees almost
nothing. Confirmed in play: a miner who reaches level 150 is told about Tailings, then hears
nothing at all until Stone Fist at level 400. That is 250 levels of silence.

The perks are not idle in that stretch. Vein Miner is on a straight line to 64 blocks at level
1000, so it grows by about six hundredths of a block per level. The number is moving the whole
time; the player simply has no way to see it. A level is 17,000 experience in every skill, so
an hour of focused work is between two and three levels in a gathering skill, and less than one
in a combat skill.

So the problem is not pacing. It is that real progress is invisible between milestones.

### What to show, and where

Three surfaces exist, and all three are driven from the server with no client mod. Checked
against this version:

| Surface | How | Suits |
|---|---|---|
| Above the hotbar | `ServerPlayer.sendOverlayMessage` | a brief line while an activity is running |
| Chat | `ServerPlayer.sendSystemMessage` | levels and milestones, as now |
| Bar at the top | `ServerBossEvent.setProgress` | a filling bar during a burst of activity |

The above-hotbar line is the one that was built, because it appears and then leaves on its own,
and it never scrolls chat away. The game fades that text roughly three seconds after it is sent,
which is the fade the design wanted and costs nothing to obtain: to keep the line up, keep
sending it; to make it go away, stop.

### Holding one skill while the others earn quietly

A player crossing a hillside breaks stone, then dirt, then grass inside a few seconds. Those are
three separate skills. A line that flipped to whichever block was hit last would be unreadable,
so one skill holds the line and the rest stay silent while still earning in full.

1. The first skill to earn anything takes the line and holds it.
2. More of the same skill refreshes the hold, so continuous work never drops the line.
3. Another skill during the hold is recorded and paid, and shows nothing.
4. When the hold ends, the line goes to the most recently used skill, if the player used one
   within the handover window; that skill then holds it in turn.
5. When the hold ends and nothing was used inside the handover window, the line is simply not
   sent again, and the game fades it out.

Three timings govern this. They are presentation rather than balance, so they live as named
constants in `ProgressHud` rather than in the skill files, and changing one means a rebuild.

| Timing | Value | What it decides |
|---|---|---|
| Hold | 8 seconds | how long one skill keeps the line after its last block or hit |
| Handover window | 3 seconds | how recent another skill must be to take the line over |
| Refresh | 1 second | how often the line is re-sent, which also caps the update rate |

Rule 4 is deliberately the most recent skill rather than the biggest earner in the window. The
line should follow what the player's hands are on, and a player who has moved from stone to dirt
has moved on whatever the totals say.

### The rules it obeys

- **Only while the activity is running.** It appears on an action that earned experience, and
  stops appearing once the player stops. It is not a permanent overlay.
- **One skill at a time.** The skill holding the line, never a summary of all twelve.
- **Never more than once a second.** Vein Miner breaks up to 256 blocks in one swing; a message
  per block is unusable. The refresh timing is the cap.
- **Off by a per-player switch.** `/skills display off` turns it off, `/skills display on` turns
  it back on, and `/skills display` reports which it is. The setting is stored on the player the
  same way levels are, so it survives a restart and a death.
- **It carries no information `/skills` does not.** This is the same number, shown without
  asking, so the two can never disagree.

Creative and spectator players earn nothing, so they see nothing. That is the same rule the
experience system already applies, not a separate decision.

### What it says

The skill, the level, and how far through the level the player is:

```
Mining 150 █████░░░░░ 8,430 / 17,000
```

Ten cells, filled in green and empty in dark grey, with the numbers in grey. The bar was chosen
over a bare percentage because it reads without being parsed, which is the whole point of a line
you glance at while mining. It started at sixteen cells and was cut to ten in play, because the
first version took up too much of the screen.

Still open, and deliberately left out of the first version:

- Whether a near-level-up, say the last five hundred experience, is worth a different colour.
- Whether a skill whose experience faded, such as plain stone past level 300, should say so.
  It is the clearest place to teach a player why their stone pays less than it used to, but it
  also risks reading as a fault.
- Whether the three timings should move into a data file once they have been played with.


## 11. What counts, and how fast it pays

Two findings from the first real play session, one settled and one still open.

### Farms count, for the two skills that are about growing things

**Woodcutting and herbalism no longer refuse a block the player placed.** A planted sapling
becomes a grown tree, and replanting is the whole of farming, so refusing a farmed log or a sown
crop punished the way this server is meant to be played.

**Mining and excavation keep the restriction.** A cobblestone generator and a bucket of dirt are
not farms; without the rule, either skill could be levelled by placing a block and breaking it
again forever.

Herbalism is protected a second way, which is why loosening it is safe: wheat halves in value by
level 200, sugar cane by 150 and bamboo by 50, so a staple farm stops carrying the skill on its
own. **Woodcutting has no fading sources at all**, so nothing yet stops a large tree farm from
being the fastest woodcutting in the game. That wants a decision.

### A beacon pays far faster than the design assumes

Measured in play at Mining level 150, with a beacon:

| | Rate | Minutes per level |
|---|---|---|
| What the design assumes | 42,500 xp/hour | 24 |
| What a beacon actually gives | about 680,000 xp/hour | 1 to 2 |

That is roughly **sixteen times** the intended rate. The cause is simple: every payout in the
game is per block, and a beacon raises how many blocks a player breaks per second. Deepslate pays
30 and does not fade, so a level is 567 blocks, which is about six blocks a second over ninety
seconds. That is an ordinary rate for haste plus an efficient pickaxe.

Because every cost scales together, the fix is a single multiplier and the block mix does not
matter: multiplying the cost of a level by k multiplies the time by k.

| Target | Multiplier | Mining `base` becomes | Level 1000 after this much solid beacon mining |
|---|---|---|---|
| 3 minutes | x2 | 34,000 | 50 hours |
| 5 minutes | x3.3 | 56,667 | 83 hours |
| **8 minutes** | **x5.3** | **90,000** | **133 hours** |
| 12 minutes | x8 | 136,000 | 200 hours |
| 24 minutes | x16 | 272,000 | 400 hours |

The last column is hours of *solid mining*, where section 7's four hundred hours means *total
time played*. A player who spends a third of their time mining reaches level 1000 in about four
hundred total hours at the x5.3 row, which is the one that keeps the original promise.

### What was decided

**Eight minutes a level, mining only, and logs left alone.**

`mining.base` is now **90,000**, up from 17,000. To keep the hours axis meaning the same thing in
every skill, `estimated_xp_per_hour` was raised with it, to **225,000**: that is the observed
beacon rate of 680,000 taken at a third of total play, which is what a player gets when mining is
their main activity but not their only one. Base stays at 0.4 times the rate, so the workbench and
the start-up log still report level 1000 at four hundred total hours, and a level is about eight
minutes of solid beacon mining.

Two consequences, both deliberate:

- **Existing mining levels fall.** A level is now five and a third times dearer, so experience
  already banked buys fewer levels. The experience itself is untouched: totals are what is
  stored, and the level has always been derived from them.
- **Mining is now the slowest gathering skill by a wide margin.** Woodcutting, excavation and
  herbalism keep their old rates, because only mining was actually measured against a beacon.
  Once the same measurement exists for the others, they should move the same way.

Common logs were left without a fade, so a tree farm is the fastest woodcutting in the game. That
is a choice rather than an oversight: farms are meant to be rewarded on this server. It is the
first thing to revisit if woodcutting starts outrunning everything else.

### Every log pays the same

"Common log" was never a real category, and in practice every species can be farmed, so the old
spread from oak at 70 to pale oak at 130 rewarded nothing in particular. A log is now a log.

| Logs | Pays | Why |
|---|---|---|
| Oak, birch, acacia, cherry | 90 | the baseline |
| Mangrove | 100 | the awkward one to farm by hand |
| Spruce, jungle, dark oak, pale oak | 80 | grow as large trees, so one planting yields far more |
| Crimson, warped | 35 | a bone-mealed huge fungus is the most bulk-farmable wood there is |

The adjustments are about how hard the wood is to get, never about what it is. Across the nine
overworld logs the average fell from 94.4 to 86.7, so this is a slight overall slowdown as well
as a flattening.

### The same measurement, applied to the other three

Mining now asks for 3,000 deepslate to buy a level. The other three gathering skills were not
touched, and in blocks they ask for a small fraction of that:

| Skill | A typical block | Blocks per level |
|---|---|---|
| **Mining**, corrected | deepslate at 30 | **3,000** |
| Excavation | dirt, sand or gravel at 40 | 396 |
| Herbalism | wheat at 50 | 309 |
| Woodcutting | oak at 90 | 222 |

Blocks are the common currency and a beacon raises blocks per second for all four, so this
comparison needs no assumption about break rate: **the other three are between seven and thirteen
times cheaper per level than mining now is.** Sand and gravel in particular break faster than
deepslate, so excavation is understated here rather than overstated.

The scope decision was "mining only", taken when only mining had been measured. The arithmetic
above arrived afterwards and argued the other way, and all four have now been set against each
other by hand.

### Where the four gathering skills stand

Mining is the reference at 90,000 a level. The others are set as a share of it, and the share is
a judgement about what else the skill has going for it rather than a measurement.

| Skill | A level costs | Share of mining | A typical block | Blocks per level |
|---|---|---|---|---|
| Mining | 90,000 | 100% | deepslate at 30 | 3,000 |
| Excavation | 67,500 | 75% | dirt or sand at 40 | 1,688 |
| Woodcutting | 40,000 | 44% | oak log at 90 | 444 |
| Herbalism | 30,880 | 34% | wheat at 50 | 618 |

**Excavation at three quarters.** Digging is pure volume. There is no equivalent of an iron or
diamond seam to lift a session, so a digger who breaks the same number of blocks as a miner earns
less by chance and more by effort, and the cheaper level is what pays that back.

**Woodcutting and herbalism doubled, and no more.** Both are farm skills now that a planted
sapling and a sown crop count, and farms are meant to be rewarded here. Herbalism is also the only
one of the four that limits itself, because its staples fade: wheat halves by level 200, sugar
cane by 150, bamboo and short grass by 50.

`estimated_xp_per_hour` moved with every base, staying at two and a half times it, so the hours
axis still means total time played and every skill still reports level 1000 at four hundred hours.
The rates are no longer the recorded ones; each file's `rate_basis` says how it was derived.

Two things this leaves standing:

- **Woodcutting is still about seven times cheaper per level than mining**, in blocks. "A little
  bit" was the instruction, this is what a little bit looks like, and it was confirmed as intended
  once the gap was put in front of the decision. It is settled, not pending.
- **Woodcutting has no fading source at all**, so a large tree farm remains the fastest
  woodcutting in the game. It is the first place to look if the skill runs away.

Levels already banked fall wherever a cost rose, because experience is stored as a total and the
level has always been derived from it. Nothing was lost; a level simply buys less.


## 12. Perks that do something

Thirty perks and six active abilities are described in this document. **Thirteen perks and one
ability now happen in the game.** The other seventeen perks and five abilities are still numbers
it reports and never acts on, and `/skills <skill>` marks each of those **(not built yet)** so
nobody has to guess which is which.

`docs/TESTING.md` is the list of what to check in a real world. Seven of the thirteen have now
been seen working in play: Lifesteal, Disarm, Cripple, Arrow Retrieval, Double Drops, Rhythm and
Roll. The damage-shaping perks could not be told apart from an ordinary hit by eye, which is what
the design intended but is not the same as being confirmed.

### What works

| Perk | Skill | What it does | At level 1000 |
|---|---|---|---|
| Lifesteal | Swords | melee damage returns as health | 15% of the hit |
| Momentum | Swords | flat extra damage over five unbroken hits | +4 health points |
| Finisher | Swords | a mob under a share of its health dies outright | under 20% |
| Critical Strikes | Axes | a chance for the hit to land twice over | 37.5% of hits |
| Disarm | Axes | a chance to knock a mob's weapon out of its hands | 30% of hits |
| Crush | Maces | a flat percentage on top of every mace hit | +12% |
| Cripple | Maces | a chance of slowness on hit | 40% of hits |
| Arrow Retrieval | Archery | the arrow comes back from any hit that lands, not only a kill | always |
| Double Drops | Herbalism | a harvest yields twice, and past certainty sometimes three times | always doubles |
| Rhythm | Woodcutting | haste while chopping, refreshed by each log | Haste IV |
| Roll | Acrobatics | a chance to absorb a fixed bite out of a fall | always, 7 or 14 points |
| Dodge | Acrobatics | a chance to halve an incoming hit | 50% of hits |
| Trailblazer | Acrobatics | faster on a dirt path | +80%, which is Speed IV |
| Super Breaker | Mining | an armed burst of mining speed | Haste IX for 22s, every 4 minutes |
| Vein Miner | Mining | one swing takes the whole connected vein | 64 further blocks |
| Sever | Swords | a chance for a mob to drop its own head | 25% of sword kills |
| Ground Pound | Maces | a mace slam throws everything nearby | 6 blocks of radius |
| Recall | Archery | a landed arrow comes back on its own | 80% of arrows |
| Farmer's Diet | Herbalism | food restores more hunger | 5 extra points |

### How a perk changes how hard a hit lands

The game will let a mod refuse a hit outright but gives no way to resize one. Five of these perks
need exactly that: a critical, a crush, a momentum bonus, an execution, and a dodge.

They all work the same way. The game's own hit lands, or is refused, and the mod **books a second,
corrected hit for the next tick**. A tick is a twentieth of a second, so from the inside it reads
as one blow.

Doing it immediately instead would mean calling into the damage pipeline while the pipeline is
halfway through the first hit, which is the kind of re-entrancy that produces bugs nobody can
reproduce. The delay removes the problem rather than guarding against it. While the booked hits are
being applied the mod knows it, so a critical can never set off another critical.

Dodge and Roll refuse the hit outright and then book the part that should still land. That order
matters: a hit that would have killed the player never lands at all, so there is no instant where
they are dead and waiting to be put right - which is why simply healing them afterwards would not
have done.

### The rules that live in the machinery

- **A clamping perk fires at most once**, because its number is a probability and a probability
  cannot pass certainty. A cascading perk takes one helping per whole hundred and rolls for the
  remainder, so 150% always doubles and trebles half the time. Only Double Drops cascades.
- **Nothing decides a number locally.** Every perk asks the data what it is worth at the player's
  level, through the same call `/skills` uses, so the figure a player reads and the figure that
  fires are the same figure by construction. Where a perk needs a second figure the curve does not
  describe - how hard a critical lands, as against how often - that figure went into the data too,
  as `critical_multiplier`, rather than being invented in the code.

### Double Drops refuses a block the player placed

Almost every herbalism block can be placed from the inventory - a flower, a lily pad, bamboo, a
pumpkin - so without that rule, placing one and breaking it again would hand back two. At level
1000 the perk is certain, which makes that an unlimited supply of anything herbalism touches.
Experience can afford to be generous about placed blocks because experience is not an item. A drop
cannot.

The cost is real: the mod cannot tell a replanted crop from a placed block, so a farm harvested in
the same session it was sown loses the perk. It is also forgotten on restart, like every placement
record. Erring against an unlimited supply is the right way round, but this is the clearest reason
yet to replace the in-memory record with proper per-chunk storage, which section 9 already lists.

### Deviations, decided rather than hidden

- **Cripple does not scale with the attack charge**, as mcMMO's does. The charge has already been
  reset by the time the game reports the hit, so scaling it would mean reading a figure that is
  always zero.
- **Rhythm and Trailblazer land on whole effect steps.** They are granted as the game's own haste
  and speed, which come in whole levels. At level 1000 both land exactly on their intended value;
  below that they step rather than slide.
- **Super Breaker's strength does not scale**, only its duration does, as in mcMMO. The strength
  is fixed at the one level that matters: Haste IX, which is what breaks deepslate in a single
  tick with an Efficiency V pickaxe. Deepslate is hardness 3 and a block breaks in one tick once
  mining speed reaches thirty times hardness, so ninety. A diamond pickaxe is 8, Efficiency adds
  level squared plus one, so 26 at Efficiency V, giving 34. Haste multiplies by one plus a fifth
  per level, so Haste VIII reaches 88.4 and misses; Haste IX reaches 95.2. Netherite is 9 and
  arrives at Haste VIII, so nine is the figure that works for both. Deepslate ore is hardness 4.5
  and stays slower on purpose.

### Checking a perk that is built to be invisible

Six of the thirteen reshape a hit, and were built so that a player cannot tell them from an
ordinary blow. That was the point, and it is also why none of them can be confirmed by watching:
a perk that never fires looks exactly like a perk that is merely rare.

`/skills hits on` prints one line per hit, naming every perk that was reached, the chance it was
rolled against, what it decided and what actually landed. It is a diagnostic and changes nothing
about the game. The line is gathered over one tick and sent at the end of it, after the booked
damage has been applied, so what was decided and what arrived appear together:

```
hit Zombie for 7.00 with diamond_axe  |  Critical Strikes 37.5% booked 7.00  |  Disarm 30.0% no  |  landed 7.00
```

It also made one thing visible that was not obvious from the code: on a sword, Lifesteal heals
from the booked hit as well as the blow, because the booked hit is damage dealt like any other.
That is recorded rather than quietly changed.

### Saying so out loud

Every sound the mod plays is one the game already ships, used for what it already means:

**Nothing a perk does happens silently.** A perk the player cannot perceive is indistinguishable
from a perk that is broken, and these exist to make a level feel like it bought something. Every
built perk, the one active ability, every level and every unlock has a cue, and every perk built
from here on ships with one.

| What happened | What you hear | What you see |
|---|---|---|
| A level | a short bright ping | the chat line |
| Something unlocked | the experience-level fanfare | a line naming it |
| Critical Strikes | a trident impact, pitched up | critical sparks |
| Finisher | the same impact, pitched low | enchanted sparks |
| Momentum, each hit | a chime, pitch rising with the streak | nothing |
| Momentum at full streak | a bell, once | critical sparks |
| Disarm | an anvil clang, pitched up | a sweep |
| Crush | a quiet heavy thud | nothing |
| Cripple | honey sliding | slime |
| Lifesteal | a small glug | hearts |
| Arrow Retrieval | the item-pickup sound | nothing |
| Double Drops | a bright chime at the block | the bone-meal sparkle |
| Rhythm | a resonant chime, when the haste is new | the effect icon |
| Trailblazer | a beacon note, when the speed is new | the effect icon |
| Dodge or Roll | the missed-swing sound | a puff of cloud |
| Super Breaker armed | a beacon powering up | the chat line |
| Super Breaker fires | a conduit activating | Haste IX on the bar |
| Super Breaker ready again | a quiet beacon note | the chat line |

**A cue that fires during a hit must not be a sound the game plays during a hit.** The first
attempt gave Critical Strikes the vanilla critical sound, Momentum the vanilla weak-attack sound
and Disarm the sound of an item lifted out of a frame. None of the three could be heard in play:
the first two were competing with the identical sound the game had just made, and the third is far
too quiet for a fight. They now use impacts nothing else makes in melee, and that rule is why.

Crush is the one that stays quiet on purpose: it fires on every mace blow and a loud cue each time
would be a sound effect rather than information. Momentum also fires every blow, but its pitch
climbs as the streak builds and drops back when a hit breaks it, so the repetition is the signal
rather than noise, and it is the only indicator of that streak anywhere in the game.

Rhythm and Trailblazer are refreshed constantly, every log or every tick on the path, so they
sound only when the effect is new: when the player had none, or a weaker one. Stepping onto a path
with a beacon's haste already running is silent, because nothing changed.

Every sound is one the game already ships, used for what it already means. All of them live in one
file, so the vocabulary can be read in one place rather than hunted through thirteen perks.

### Taking more than one block

Vein Miner and Tree Feller both break a connected run of blocks, so the rules that make that safe
live in one place rather than two:

- **Each block is taken the way the player would have taken it**, through the game's own
  `playerDestroy` with the tool actually in hand. Fortune and Silk Touch apply, the experience orbs
  an ore owes still appear, and the statistics still count. Removing the block and handing out its
  loot by hand would quietly lose all three, and the loss would look like a balance decision rather
  than a bug.
- **The tool is never destroyed by it.** A sweep stops with one point of durability left. Losing a
  pickaxe to a perk the player did not ask for on this particular swing is worse than taking a
  smaller vein.
- **A sweep cannot start a sweep**, guaranteed by a flag rather than by the fact that the event
  does not happen to recurse.
- **Connectivity is all twenty-six neighbours**, not the six faces. Veins and branches both run
  diagonally, and stopping at a corner reads as broken rather than careful.
- **Only the same block follows.** Copper next to iron stays two veins; the alternative is one
  swing clearing a cave wall.
- **A placed block pays nothing**, exactly as it does when broken by hand.

### Three problems the game does not want solved

Three of these needed a way round rather than an API, and each way round is worth recording
because the obvious attempt fails.

**Ground Pound: the slam is over before the hit is reported.** A mace hit only counts as a slam if
the player was falling, and the game resets the fall before it tells a mod about the hit, so asking
afterwards always answers no. This was abandoned once for exactly that reason. The way round is not
to ask afterwards: the mod watches the fall every tick while the player is airborne and keeps the
last height, which is still there a tick later. The perk that could not be told from an ordinary
hit now can be.

**Recall: the game marks a landed arrow privately.** There is no event for an arrow stopping and no
public way to ask one whether it is stuck. "Not moving, and has existed for half a second" stands in
for it, checked once a second over the player's own arrows: an arrow in flight always has speed and
an arrow in the ground never does.

**Farmer's Diet: there is no event for finishing a meal.** A player eating holds the food with a
countdown attached, so the tick before that countdown reaches zero is the moment the meal is certain
to land — early enough that the extra arrives in the same mouthful, late enough that a cancelled
meal pays nothing.

**Sever: the heads belong to someone else.** The More Mob Heads datapack gives 84 mobs a head and
drops it on a one-percent roll. Copying those textures into this mod would be duplicating data that
is already installed, and rewriting the pack's loot tables would break the moment either side is
updated. So the perk rolls its own chance from the skill file and then asks the pack's own table for
the item. That table carries its own one-percent condition and cannot be asked to skip it, so it is
rolled until it yields, up to a firm cap of four hundred tries — a bounded loop of a few hundred
comparisons, run on a quarter of sword kills. What comes back is the pack's exact head, variant and
all, and nothing about it lives here.

### Why the remaining ten perks and five abilities are not built

Eighteen of the twenty-eight perks are built. Two more were dropped rather than built, because
they cannot be done server-side at all. Ten are left.

| Needs | Perks waiting on it |
|---|---|
| **A mixin**, which is code injected into one of the game's own methods. The mod has never used one: everything so far hooks a published event. Eight perks cannot be reached any other way, each needing a different injection point. | Mending Efficiency, Template Saver, Reforge, Catalysis, Longer Fuse, Stable Mixture, Silent Step, Soft Boots |
| **A treasure table, which does not exist in any skill file yet.** The tiers have been decided in conversation (sherds are collectible, armour trims are trophy) but never written down, so there is nothing to roll on. | Archaeology, Treasure Hunter |
| **The ability machinery.** Tree Feller needs its block budget read out of the data the way Super Breaker's duration now is; Giga Drill Breaker is Super Breaker's own pattern on a shovel; Green Terra and the two combat abilities need no block sweep at all. | *(the five active abilities)* |

**Dropped, not waiting.** Both were cut on 2026-12-26 because the server cannot do them:

| Dropped | Why |
|---|---|
| **Ore Sense** | Outlining ore through stone means sending the client something to draw. |
| **Steady Aim** | The bow's time to full draw is timed and animated by the client. |

Mixins are the next piece of work worth doing: it is one piece of new infrastructure and it
releases eight perks, more than anything else left.
