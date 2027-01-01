---
title: Smithing
tags:
  - skill
  - crafting
---

Repair and Smithing merged into one skill. Its job: everything you make, mend and improve. Its identity: gear you make yourself beats gear you trade for.

## At a glance

| | |
|---|---|
| One level costs | 2,800 XP |
| A typical hour earns | 7,000 XP, about 2.5 levels |
| One level is worth | about 24 minutes of play |
| Level 1000 takes | about 400 hours |
| Perks | 9 |

## Perks

### Mending Efficiency

Each experience orb that Mending consumes restores more durability.

**Unlocks at level 1.**

| Level | Strength |
|---:|---|
| 1 | +0% damage |
| 100 | +10% damage |
| 250 | +25% damage |
| 500 | +50% damage |
| 1,000 | +100% damage |
| 2,000 | +105% damage |

> [!warning] Hard ceiling
> It never goes above +300% damage, however high the level.

### Template Saver

Chance to keep a smithing template when it is consumed. The asymptotic curve is correct here and nowhere else in this mod: a probability genuinely cannot pass 100%, so approaching it forever is the right shape. Level 300 gives 50%, level 900 gives 75%, level 2700 gives 90%.

**Unlocks at level 1.**

> [!warning] Hard ceiling
> It never goes above 100% chance, however high the level.

### Reforge

At an anvil: the enchanted piece in the left slot, an amethyst shard in the right, and the enchantment's own name typed into the rename box. The anvil then quotes a price in experience levels, three times the level being attempted, so Efficiency IV to V costs fifteen. Take the result and that one enchantment rises by one, holds, or falls by one. Nothing else on the piece is touched, it never passes the enchantment's natural maximum, and it never destroys it outright. The number here is the chance it rises; the chance it falls runs from 40 per cent down to 5 across the same range, and the two figures are fall_chance_at_zero and fall_chance_at_1000 rather than a curve, because a curve in this file only ever climbs. It unlocks at 400 rather than at 0, which is a change made on 31 December 2026 when it was finally built: below level 421 the chance of falling is higher than the chance of rising, so an earlier unlock would have been a button that costs experience to make your gear worse. 400 is where the gamble becomes roughly even, and it improves from there. The outcome is rolled when the result is taken, not when it is previewed, so retyping the name is not a way to re-roll it.

**Unlocks at level 400.**

| Level | Strength |
|---:|---|
| 400 | 24% chance |
| 500 | 30% chance |
| 1,000 | 60% chance |
| 2,000 | 61% chance |

> [!warning] Hard ceiling
> It never goes above 85% chance, however high the level.

### Forging: Unbreaking

One extra level of the enchantment on anything you craft that can wear out, granted the moment it leaves the crafting grid and past the level the game would otherwise allow. Unbreaking I on a fresh tool is small, and an anvil can still take it the rest of the way. What it buys is a reason to craft at all. Trading and looting are untouched, which is the whole point: this is what crafting buys that a villager cannot sell.

**Unlocks at level 100.**

Once unlocked it is simply on, and it does not grow with level.

### Forging: Efficiency

One extra level of the enchantment on a crafted pickaxe, axe, shovel or hoe, granted the moment it leaves the crafting grid and past the level the game would otherwise allow. This is the one with teeth. Breaking stone in a single tick needs a mining speed of 45. A diamond pickaxe at Efficiency V reaches 34 and netherite 35, so neither gets there; at Efficiency VI diamond reaches exactly 45 and netherite 46. A crafted pickaxe can therefore instant-break stone and a traded one never can. Trading and looting are untouched, which is the whole point: this is what crafting buys that a villager cannot sell.

**Unlocks at level 400.**

Once unlocked it is simply on, and it does not grow with level.

### Forging: Protection

One extra level of the enchantment on crafted armour, granted the moment it leaves the crafting grid and past the level the game would otherwise allow. The last of the three and the most expensive, because armour is the slot a player is least willing to replace. Trading and looting are untouched, which is the whole point: this is what crafting buys that a villager cannot sell.

**Unlocks at level 800.**

Once unlocked it is simply on, and it does not grow with level.

### Understanding the Art

Extra vanilla experience for every item taken out of a furnace, on top of what the furnace already owed.

**Unlocks at level 600.**

| Level | Strength |
|---:|---|
| 600 | 2 |
| 1,000 | 3 |
| 2,000 | 4 |

> [!warning] Hard ceiling
> It never goes above 6, however high the level.

### Forging Mastery

The last thing smithing has to offer. Half of crafted digging tools leave the grid with one of two things the game will not otherwise give: Silk Touch II, or Fortune V. Which one is a coin toss, and the game treats the two as mutually exclusive anyway, so a tool is one or the other for life. 20, which is 43 per cent more and comfortably short of double; those figures come from the game's own ore_drops formula, where the multiplier is a uniform roll from one to the level plus one with the bottom two outcomes both counting as one. Silk Touch II is the more interesting of the two: at that level a tool can take a monster spawner out of the ground, and the spawner it drops keeps its own spawn data, so it still spawns whatever it spawned before.

**Unlocks at level 1,000.**

| Level | Strength |
|---:|---|
| 1,000 | 50% chance — Half of crafted digging tools, and never both at once. |

> [!warning] Hard ceiling
> It never goes above 50% chance, however high the level.

### Disenchant

At an anvil: the enchanted piece in the left slot, a plain book in the right, and the enchantment's own name typed into the rename box. Take the result and that one enchantment comes off the piece and arrives in your pack as an enchanted book, at the level it was. Everything else on the piece stays exactly where it was, which is the whole difference between this and a grindstone: the grindstone strips the lot and hands back nothing but experience. The figure here is the price in experience levels for each level of the enchantment being pulled, and it falls as the skill grows, which is what the level buys. It descends through its ranks rather than climbing, so it carries no hard stop: a ceiling takes the lower of the two and would pin the price to the ceiling instead.

**Unlocks at level 200.**

| Level | Strength |
|---:|---|
| 200 | 5 — Five levels a rank at unlock, so pulling Efficiency IV costs twenty. |
| 400 | 4 |
| 700 | 3 |
| 1,000 | 2 — Two levels a rank, so the same book costs eight. |

## How levelling works

Every level of Smithing costs the same 2,800 XP, so your level is a straight measure of the hours you have put in. There is no soft cap and no reset.
