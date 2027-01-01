---
title: Where the numbers come from
tags:
  - reference
---

Nothing on this wiki is invented, and nothing is a simulation. This page is the working behind every figure, so that it is not lost.

## Two numbers decide a skill

Both live in the skill’s own file, and the mod reads the same file the wiki does.

- **What one level costs**, in XP. Every level costs the same; there is no curve.
- **What an hour earns**, in XP.

Hours to level 1000 is the first divided into the second, a thousand times over. It is **worked out, never stored**, so a skill whose cost is retuned cannot go on advertising its old pace. See [[pacing|How long things take]] for the table.

> [!warning] "Hours" means total time played
> Not hours spent on that skill. The server knows how long you played and what you did, not how you split the time. A rate is what a player earns when that skill is their **main activity**, across all their play.

## The evidence

**2,018 hours of recorded play, across 17 player records on two servers.** These are the game’s own statistics, copied off the servers. Not a simulation, not a guess.

The largest single record is about 1,480 hours, so the figures are weighted heavily towards long-running play rather than a handful of short sessions.

Of the 12 skills, **8 rates are worked out from those statistics and 4 are stated assumptions**. An assumption is marked as one in the data and flagged on the pacing page, because a figure nobody measured should not be dressed up as one somebody did.

## How real play compares to the assumption

![Each skill’s measured rate divided by the rate a focused player is assumed to earn](experience-rates.svg)

A dot on the dashed line is a player earning exactly the design rate. Left of it, somebody who did less of that activity than the design assumes; right of it, more. Hollow dots are pinned at the left edge and mean "barely touched it" rather than zero. The scale is logarithmic, so each step is a multiple rather than an addition.

**Most dots sit left of the line, and that is the point rather than a problem.** The design rate describes somebody whose main activity a skill is, and most recorded play is somebody doing something else. Where a dot sits near or past the line, that player really did specialise.

## The two deliberate exceptions

Everything else lands on four hundred hours. These do not, by decision:

- **Herbalism**, which works out at about 324 hours. The earning rate is unchanged, so herbalism now levels about a quarter faster than the other eleven: roughly 3.1 levels an hour against 2.5, and level 1000 at about 320 hours rather than 400. This is a deliberate exception to the one-pace rule, not a drift.
- **Fishing**, which works out at about 100 hours. At 8,000 a level and the assumed hundred catches an hour, level 1000 is about 100 hours of actual fishing rather than 400. This is the second deliberate exception to the one-pace rule, after herbalism.

## What the figures do not cover

- **Nothing here accounts for a farm.** A tree farm or a mob grinder beats every rate on this wiki. Woodcutting has no fading source at all, so a tree farm is the fastest woodcutting in the game. That is accepted rather than balanced against.
- **Acrobatics is absent from the chart.** The game records distance fallen but not the damage taken from it, so there is nothing to measure and a dot would imply a precision that does not exist.
- **Where a figure could not be measured, it says so** rather than being modelled and presented as evidence.
