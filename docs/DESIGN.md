---
title: bcMMO Design Decisions
date: 2026-12-21
author: Cameron Badger
tags: [minecraft, fabric, mcmmo, balance, documentation]
---

# bcMMO — Design Decisions

> **Partly superseded.** Sections 2 and 3 below describe the root curve and the fast
> levelling pace, both of which were replaced during design. The curve is now linear to
> the perk's full value at level 1000, then a slow tail forever, and mcMMO's own slow
> experience rates are kept. For the current curve, the perk list and the rules behind
> them, read `SKILL-DESIGN.md`.
>
> The four files in `data/skills/` and the balance workbench have both been rebuilt on the
> current model, so what you can run now matches `SKILL-DESIGN.md`, not the sections below.

A server-side skill-levelling mod for Fabric on Minecraft 26.4, in the spirit of mcMMO,
for a private server among friends.

## 1. Settled decisions

| Decision | Choice | Reason |
|---|---|---|
| Licence | GPL-3.0, matching mcMMO | No mcMMO code is used, so this is a choice rather than an obligation; it is the honest licence for a design borrowed wholesale, and share-alike costs nothing when the source is handed to friends anyway |
| Install side | Server only | Vanilla clients can join; no launcher changes for anyone |
| Configuration | Plain JSON, one file per skill | Single source of truth for both the mod and the balance tool |
| Level cap | None | Levels rise forever |
| Benefit curve | `value = a × level^(1/root) + offset` | Significant diminishing returns with no ceiling |
| Experience cost | Flat per level (`growth: 0`) | The root curve already supplies all of the taper; stacking a steep cost curve on top makes late play feel pointless |
| Communication | Percentages | Easy to explain and to compare |

## 2. The curve

Every scaling perk uses the same three-parameter form:

```
value(level) = a × level^(1/root) + offset
```

`a` is never typed by hand. Each perk declares an **anchor** — what it is worth at a
benchmark level — and the coefficient is derived from it:

```
a = (anchor.value − offset) / anchor.level^(1/root)
```

Properties that matter:

- **No ceiling.** Every level, forever, gives a real non-zero gain.
- **Doubling costs `2^root` times the levels.** At a cube root, twice the bonus takes eight times the levels.
- **A negative offset is a free unlock gate.** The perk reads as zero until the curve climbs past it. Results are clamped at zero.

## 3. Pacing

With `growth: 0` the cost per level is constant, so **level is a direct measure of hours played**.
That makes the charts honest and the levels comparable across skills.

Each skill file carries `estimated_xp_per_hour` (an assumption about play rate) and
`intended_levels_per_hour` (the pace it is meant to climb at). The experience base is
simply one divided by the other.

| Skill | Levels per hour | Level at 100 hours |
|---|---|---|
| Mining | 1.2 | 120 |
| Woodcutting | 1.0 | 100 |
| Swords | 0.9 | 90 |
| Acrobatics | 0.5 | 50 |

Acrobatics is deliberately the slowest, because it is passive and always on.

## 4. Perk shapes

Everything in the mod is one of five things, and only the first four scale.

1. **Chance** — percentage odds of a bonus event.
2. **Scalar** — a percentage added to a number the game already has.
3. **Thrift** — a percentage of a cost avoided.
4. **Window** — seconds an active ability runs. Written in seconds, because percentages read badly here.
5. **Unlock** — a flat capability at a fixed level. Listed under `milestones`, and does **not** scale.

### Overflow

`overflow: "cascade"` on a yield perk means value past 100% rolls up rather than being wasted:

```
 80% → 80% of the time you get two
150% → always two, and half the time three
320% → always four, and a fifth of the time five
```

This is why drop perks need no limit at all.

### Hard stops

`hard_stop` is a **correctness limit, not a balance opinion**. It exists where exceeding a
value makes the game misbehave rather than merely makes a player strong, and every one
carries a written reason.

| Perk | Stop | Why |
|---|---|---|
| Acrobatics · Dodge | 40% | The single most dangerous number in the mod — past this a player is effectively unkillable in melee |
| Acrobatics · Roll | 85% | Fall damage must stay a real threat |
| Acrobatics · Soft Landing | 80% | Roll plus full reduction would make falling free |
| Mining · Quick Hands | 150% | Blocks break faster than the break can be processed, and drops are lost |
| Tool Care (both) | 90% | A tool that never wears out removes repair from the game |

Woodcutting's Tree Feller also carries a `block_budget` curve with a 400-block stop, because
one swing on a large jungle tree is otherwise hundreds of logs and a visible server stall.

## 5. Anti-farm rules

Experience is only paid for content that was not manufactured:

- `natural_blocks_only` refuses experience for blocks a player placed.
- `fading_sources` halves a source's payout as the skill grows, so plain stone, leaves and
  spawner mobs stop carrying a skill on their own and players are pushed toward richer content.

## 6. The balance workbench

`tools/balance/index.html` reads the same JSON the mod reads, so a chart can never disagree
with the game.

- **What a level is worth** — one skill at a time, every percentage perk against level, log axis.
- **Power against hours played** — all four skills' percentage perks summed, against time. This is a crude index, not a physics model: it adds percentages of different kinds together and is for spotting runaway skills, not for precision.
- **Table view** — the same numbers exactly, at five time markers.
- **Export JSON** — writes the edited files back out.

Run it by serving the project folder:

```
python -m http.server 8099
```

then open `http://localhost:8099/tools/balance/`. Opening the file straight from disk
blocks it from reading the skill files.

## 7. Not yet decided

- Which Fabric API hooks exist in 26.4 and which need patching into vanilla code directly.
- Where player data is stored, and how it survives a world reset.
- Whether the four launch skills stay at four, or grow toward the fifteen-skill catalogue.
- How active abilities are triggered without client-side key binds.
