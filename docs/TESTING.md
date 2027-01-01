# What to test

Everything in this list was written and compiled, and the shipped jar was checked to be calling
the methods it should. **None of it has been watched working in a real world.** That is what this
list is for.

Work down it in order. Each check says what to do, what should happen, and what would mean
something is wrong - the last of those matters most, because a perk that silently never fires
looks exactly like a perk that is simply rare.

---

## Before you start

- [ ] **Restart Minecraft.** The jar is installed but a running game holds the old one.
- [ ] **Be in Survival.** Every perk and every point of experience is refused to creative and
      spectator players, by design. In creative the whole mod looks broken.
- [ ] **Cheats on**, so `/skills set` works. Testing a perk at your natural level is pointless:
      these grow in a straight line to level 1000, so at level 30 most of them are worth under 1%.
- [ ] Have a mob handy that will not kill you - a zombie in a hole is ideal - and a skeleton or
      pillager for the disarm check.

---

## 1. The groundwork, already confirmed

No need to repeat these unless something looks wrong later.

- [x] All twelve skill files load, and the start-up log prints each skill's rate
- [x] `/skills` and `/skills <skill>` report levels, progress and perk values
- [x] `/skills set` and `/skills add` change a level and announce it
- [x] Breaking a block pays the exact figure the data says
- [x] A block you placed pays nothing in mining and excavation
- [x] The progress line appears above the hotbar and fades

## 2. Still unconfirmed from before the perks

- [x] **Experience for damage dealt.** Hit a mob with a sword and watch Swords rise in `/skills`.
      This has never been checked, and it is the foundation every combat perk sits on.
- [x] **`/skills display off`** stops the progress line, and `/skills display on` brings it back.

---

## 3. The eighteen perks, and the one active ability, that are built

Set the level first in each case. Values below are what the data gives at level 1000.

**For anything that reshapes a hit, turn the readout on first: `/skills hits on`.** Every hit you
deal or take then prints one line naming each perk that was considered, the chance it was rolled
against, what it decided and what actually landed. That is the only way to tell a perk that never
fires from a perk that is merely rare, and it is what the six damage perks below should be checked
with rather than by eye. `/skills hits off` stops it. A line looks roughly like this:

```
hit Zombie for 7.00 with diamond_axe  |  Critical Strikes 37.5% booked 7.00  |  Disarm 30.0% no  |  landed 7.00
```

- [x] **The readout itself** - `/skills hits on`, then hit anything.
      **Expect:** one dark line in chat per hit.
      **Wrong if:** nothing appears at all, which would mean no perk is being reached on a hit -
      check the weapon, because the line names the item it matched.

### Swords

- [x] **Lifesteal** - `/skills set <you> swords 1000`, then hit a mob with a sword.
      **Expect:** your health rises by about 15% of the damage you dealt, every hit.
      **Wrong if:** nothing happens on any hit, or it also heals you when you shoot a bow.

- [x] **Momentum** - same level. Hit a mob five times without taking any damage yourself.
      **Expect:** the hits get harder, reaching 4 extra health points of damage on the fifth.
      Then let the mob hit you once; the next sword hit should be back to the weakest step.
      **Wrong if:** the damage never climbs, or it stays high after you take a hit.

- [x] **Finisher** - same level. Whittle a mob down to under a fifth of its health.
      **Expect:** the next hit kills it outright regardless of how weak the hit was.
      **Wrong if:** a nearly-dead mob survives a hit, or healthy mobs die in one hit.

### Axes

- [x] **Critical Strikes** - `/skills set <you> axes 1000`, then hit mobs with an axe.
      **Expect:** roughly **four hits in nine** land for double damage, each with a trident
      impact and sparks. Count twenty hits.
      **Wrong if:** you never see a doubled hit, or you see a hit land three or four times over,
      which would mean a critical is setting off another critical.

- [x] **Disarm** - same level. Hit a skeleton or a pillager, repeatedly.
      **Expect:** roughly three hits in ten knock the bow or crossbow out of its hands onto the
      floor, and it stops shooting.
      **Wrong if:** it never drops, the item vanishes instead of dropping, or it works on players.

### Maces

- [x] **Crush** - `/skills set <you> maces 1000`, then hit a mob with a mace.
      **Expect:** every hit is about 12% harder than the same mace at level 0.
      **Wrong if:** damage is unchanged, or a hit lands twice over as two visible blows.

- [x] **Cripple** - same level. Hit a mob several times.
      **Expect:** roughly two hits in five give it Slowness for three seconds.
      **Wrong if:** it never slows, or the slowness never wears off.

### Archery

- [x] **Arrow Retrieval, on a kill** - confirmed working in play.

- [x] **Arrow Retrieval with an empty quiver** - carry exactly one arrow, **fill the rest of your
      inventory**, then shoot something.
      **Expect:** the arrow comes back. If there is genuinely no room for it, it drops **at your
      feet**, not at the mob.
      **Wrong if:** it appears where the mob was standing, or not at all. This is the case that
      used to look like the perk failing on the last arrow: with arrows still in the pack the
      returned one merges into that stack, so a full inventory never came into it.

- [x] **Arrow Retrieval, on any hit** - `/skills set <you> archery 1000`, then shoot a mob and
      let it survive.
      **Expect:** the arrow comes back from that hit too, not only from the hit that kills, and a
      tipped arrow comes back as the same tipped arrow.
      **Wrong if:** nothing comes back until the mob dies; or a **Piercing** bow hands back one
      arrow for every mob it passes through, because one arrow gets one chance however many
      targets it hits; or an **Infinity** bow returns arrows at all, which is deliberately
      refused because those arrows were never spent.

### Herbalism

- [x] **Double Drops** - `/skills set <you> herbalism 1000`, then break a **wild** flower, crop or
      mushroom that you did not place.
      **Expect:** two drop, every time.
      **Wrong if:** only one drops. Then check you are not breaking something you planted or
      placed this session: those are refused on purpose, so that placing a flower and breaking it
      again cannot be a way to make flowers.

### Woodcutting

- [x] **Rhythm** - `/skills set <you> woodcutting 1000`, then break a log.
      **Expect:** Haste IV appears and refreshes as you keep chopping, and fades a few seconds
      after you stop. With an Efficiency V axe, logs should break instantly.
      **Wrong if:** no haste appears, or it appears from breaking something that is not a log.

### Acrobatics

- [x] **Roll** - `/skills set <you> acrobatics 1000`, then jump off a five-block drop.
      **Expect:** no damage at all, every time.
      Then fall about twenty blocks while **sneaking**: fourteen points should be absorbed and the
      rest should still hurt.
      **Wrong if:** you take no damage from any height - that would be fall immunity, which this
      is deliberately not.

- [x] **Dodge** - same level. Stand still and let a mob hit you ten times.
      **Expect:** about **five of the ten** land for half damage, each with the missed-swing sound
      and a puff of cloud.
      **Wrong if:** you take no damage at all, or a hit that should have killed you is halved -
      the perk is meant to stand down when half the hit would still be fatal.

- [x] **Trailblazer** - same level. Walk along a stretch of dirt path.
      **Expect:** **Speed IV** while you are on it, lingering a few seconds after you step off.
      At level 400 it is Speed II and at level 750 Speed III, so check the level if the number
      looks low.
      **Wrong if:** it never appears, it keeps you fast on grass and stone too, or you rubber-band
      - snapping back a step or two means the world cannot load chunks fast enough and the top
      rank needs dropping.

### Mining

- [x] **Vein Miner** - `/skills set <you> mining 1000`, then find an ore vein and break one block
      of it with a pickaxe.
      **Expect:** the whole vein goes, up to 64 further blocks, with a tumbling sound. Fortune and
      Silk Touch apply to every block, and coal or diamond still give their experience orbs.
      **Wrong if:** only the block you hit goes; or a vein of a *different* ore beside it also
      goes, which should stay a separate vein; or your pickaxe breaks, which the sweep is meant to
      stop one point short of.
      **Also check:** place a few ore blocks yourself and break them - the sweep should still take
      them, but they should pay no experience, the same rule as breaking one by hand.

- [x] **Super Breaker** - `/skills set <you> mining 1000`, hold a pickaxe, look at **open air** or
      the sky and right-click.
      **Expect:** a green "Super Breaker ready" line in chat. Break any block within four seconds
      and you get **Haste IX for 22 seconds**, which breaks plain deepslate instantly with an
      Efficiency V pickaxe. Then a four-minute cooldown, and a line in chat when it is up again.
      **Wrong if:** right-clicking a **block** arms it - only a click at nothing should; or
      deepslate still takes more than one tick with Efficiency V; or the window arrives but
      breaking the next block re-arms it, which would mean the cooldown is not being set.
      **Note:** deepslate **ore** is harder than deepslate and stays slower on purpose. Arming,
      the window and the cooldown live in memory, so a restart forgets them.

- [ ] **Tailings** - `/skills set <you> mining 150`, then `/skills tailings add cobblestone`.
      **Expect:** a warning that names cobblestone and says it cannot be got back, and nothing
      added yet. Type the same command again within fifteen seconds and it is added, with a line
      saying the list is still off. Then `/skills tailings on` and mine some stone.
      **Expect:** no cobblestone at all - none on the floor and none in your pack - and Mining
      still rises exactly as it did before. A soft sponge sound now and then, not on every block.
      **Wrong if:** cobblestone still drops; or one confirmation lets a *different* block onto the
      list; or Mining stops paying for voided blocks; or the sound fires on every single block.
      **Also check:** `/skills tailings off`, mine again, and the cobblestone comes back while the
      list stays as it was. Then **restart the game** and `/skills tailings` - the list and the
      on-or-off state must both still be there, because this is the mod's first saved state that
      is not a level.
      **And check nothing else changed:** break a block with Silk Touch, break an ore for its
      experience orb, and let a creeper blow up a wall - none of those is on anyone's list, so all
      three must behave exactly as they always did.

- [ ] **Blast Mining** - `/skills set <you> mining 600`, place a block of TNT at the end of a long
      straight tunnel, walk back, **crouch**, hold a pickaxe and right-click it.
      **Expect:** the striker sound in your hand, the fuse lighting where the TNT is, the TNT block
      gone, and a chat line saying how far away it was if `/skills hits on`.
      **Wrong if:** it lights while you are standing up, which should arm Super Breaker instead; or
      it lights through a wall; or it lights past a hundred blocks; or the TNT block stays put
      beside the primed one.
      **Then check the reduction:** stand close enough to be caught by your own charge.
      **Expect:** about half the damage you would otherwise take, and a shield-block thud.
      **Wrong if:** a *creeper* is also softened - only TNT you lit yourself should be, because
      Blast Protection already covers the rest.

---

### Placed blocks

- [ ] **A placed block pays nothing, and still does after a restart** - `/skills set <you> mining
      1`, place a cobblestone block, break it, then check `/skills`.
      **Expect:** no mining experience at all for that block.
      **Then quit to the title screen and come back in**, place another, break it, and also break
      one you placed *before* the restart.
      **Expect:** neither pays. The one placed before the restart is the whole point of this fix -
      it used to pay full price.

- [ ] **A click that places nothing leaves no mark** - hold a cobblestone block and right-click a
      chest, then right-click a spot that is already full. Now mine the natural block you were
      aiming at.
      **Expect:** full mining experience. A failed click used to leave a mark and silently cost you
      the next block broken there.

- [ ] **Natural blocks are untouched** - mine plain stone in a cave you have never built in.
      **Expect:** full experience, exactly as before.

- [ ] **Woodcutting and herbalism still ignore the rule** - place a log and break it, then place a
      wheat crop and break it.
      **Expect:** both pay in full, because a tree farm and a replanted crop are how this server is
      meant to be played.

---

### Fishing

- [ ] **Shake** - `/skills set <you> fishing 150`, give a zombie a sword (`/item replace entity
      @e[type=zombie,limit=1] weapon.mainhand with minecraft:iron_sword`), then cast a rod at it and
      reel in while it is hooked.
      **Expect:** a snapping sound at the zombie and a quieter one at you, a sweep particle, the
      sword on the ground where the zombie is, and the zombie now empty-handed.
      **Wrong if:** the zombie takes damage - it should not be touched at all; or more than one
      piece comes off in a single cast; or its armour comes off too, which is listed as off in the
      data; or it works on another player.
      **Then check the off hand:** put something in the zombie's off hand only and cast again, which
      should take that instead.
      **And check it is silent when there is nothing to take:** hook a cow, which holds nothing.
      **Expect:** an ordinary reel with no cue at all, and a `/skills hits on` line saying so.

- [ ] **Magic Hunter** - `/skills set <you> fishing 1000`, `/skills hits on`, then fish until finds
      start coming up. Treasure Hunter is a quarter of catches at that level and this is a fifth of
      those, so expect a book roughly every twenty catches.
      **Expect:** a `Magic Hunter:` line in purple, the enchanting-table sound, enchant particles,
      and an *enchanted* book in the pack with something real written in it.
      **Wrong if:** a plain unenchanted book ever arrives; or a book arrives *as well as* a table
      find in the same catch rather than instead of it; or the usual `Relic:`/`Trophy:` lines stop
      appearing altogether, which would mean the share is wrong rather than a fifth.

- [ ] **Both survive a restart** - set the levels, confirm both work once, quit to the title screen,
      and come back in.
      **Expect:** `/skills` still shows fishing at the same level, and both still fire.

---

### Sounds and signals

- [x] **A level makes a sound** - `/skills add <you> mining 200000`, which goes through the same
      path as earning it.
      **Expect:** a short bright ping, and the usual chat line.
      **Wrong if:** silence, or it sounds exactly like picking up experience orbs while mining.
- [x] **An unlock sounds different** - add enough experience to cross level 150 in mining, or
      level 400 in acrobatics.
      **Expect:** the experience-level fanfare instead of the ping, and a chat line naming what
      was unlocked. Perks and abilities are now named on unlock too, not only milestones.
      **Wrong if:** you get the ping and the fanfare together, or the fanfare on every level.
- [x] **Every perk says something.** Nothing a perk does is silent any more. Work through the
      list and listen for each one:

      | Perk | Listen for |
      |---|---|
      | Critical Strikes | a trident impact, pitched up, and sparks |
      | Finisher | the same impact pitched low, enchanted sparks |
      | Momentum | a chime each hit with the pitch climbing, then a bell at five |
      | Disarm | an anvil clang, pitched up, and a sweep |
      | Crush | a quiet heavy thud on every mace blow |
      | Cripple | honey sliding, and slime |
      | Lifesteal | a small glug and hearts |
      | Arrow Retrieval | the item-pickup sound |
      | Double Drops | a bright chime at the block and green sparkle |
      | Rhythm | a resonant chime on the first log, not every log |
      | Trailblazer | a beacon note when you step onto the path, not every step |
      | Dodge, Roll | the missed-swing sound and cloud |
      | Super Breaker | a beacon powering up, a conduit when it fires, a note when it is ready |

      **Wrong if:** you hear nothing at all for one of them. Check the readout line first: a line
      with no sound is a sound problem, no line at all is a perk problem.
      **Also wrong if:** Rhythm and Trailblazer sound on every log and every step rather than only
      when the effect is new. Crush stays quiet on purpose, because it fires on every mace blow.
- [ ] **Momentum's pitch tells you the streak.** Hit a mob five times unbroken, then let
      something hit you, then hit it again.
      **Expect:** the pitch climbs over the five, one louder hit at the fifth, and the pitch
      drops back to the bottom after you are hit.
      **Wrong if:** the pitch never changes, which would mean the streak is not building.

---

## 3b. Running the commands from a button

Every player-facing subcommand now writes to the player it is about, not to whoever ran it. Those
are the same person when you type the command yourself, so typing behaves exactly as it did. They
are not the same when a command block runs it: Minecraft's `/execute as` changes which entity a
command acts on without changing where its reply goes, so before this change the reply landed in
the command block's own **Previous Output** box, where nobody reads it.

To wire a button to it:

1. On a server, set `enable-command-block=true` in `server.properties` and restart. In a
   single-player world, cheats must be on.
2. `/give @s minecraft:command_block`
3. Place it, set it to **Impulse** and **Needs Redstone**.
4. Put `execute as @p run skills` in it. Use `@p[distance=..8]` to stop it reaching across a base.
5. Wire a button or a pressure plate into the block.

`execute as @p run skills hits on` and `... display off` work the same way, which is the quickest
way to turn the readout on mid-test without stopping to type.

**What would mean something is wrong:** pressing the button prints nothing in chat but the command
block's output box has the text in it. That means the reply is still going to the source, so the
jar in the mods folder is the old one.

**The two operator subcommands deliberately did not change.** `/skills set` and `/skills add`
report to whoever ran them and still announce to other operators, which is where an
administrative confirmation belongs. Run from a command block, their confirmation goes to the
block, which is correct.

## 4. The risky bits, worth watching for

These are the places where this round of work could go wrong in a way a single check would miss.

- [ ] **What the readout says matches what you see.** If a line says a critical booked 7.00 and
      landed 7.00, the mob should have lost about fourteen, not seven. A booking with no landing
      means the second hit is being refused somewhere.
- [ ] **Lifesteal counts the booked hit too.** On a sword, the readout will show Lifesteal twice
      on a line where Momentum or Finisher fired: once for the blow and once for the booked part.
      That is the current behaviour, not a bug report - but it is worth deciding whether you want
      it, because it means a sword perk feeds another sword perk.
- [ ] **One blow, not two.** Critical Strikes, Crush, Momentum, Finisher and Dodge all work by
      letting the game land its hit and then booking a second, corrected hit a tick later. It
      should read as one blow. If you see two separate knockbacks or hear two hit sounds, the
      delay is showing.
- [ ] **No runaway chains.** A critical must never set off another critical. Twenty axe hits
      without a hit landing three or four times over is a good sign.
- [ ] **Nothing hits a corpse.** Killing a mob with a critical or an execution should not throw
      an error into the log.
- [ ] **Check the log once.** After half an hour of this, look for any `Exception` in
      `.minecraft/logs/latest.log`. A perk that throws will keep throwing, silently.

---

## 5. What is deliberately not built

Twenty-eight perks and six active abilities are described in the design document. **Twenty-four
perks and all six abilities are built.** Four perks are not, and `/skills <skill>` marks each of
them **(not built yet)** so the command never implies otherwise.

| Not built | Why |
|---|---|
| Archaeology, Treasure Hunter | there is no treasure table in any skill file to roll on, and the tiers have never been written down |
| Reforge | needs a whole interaction at an anvil: pick one enchantment, pay levels, raise or lose it. Not a single injection point |
| Longer Fuse | potion durations past the vanilla maximum, which is applied in several places rather than one |

Two further perks were **dropped on 2026-12-26** rather than built, and no longer appear in the
skill data at all: **Ore Sense** (outlining ore through stone has to be drawn by the client) and
**Steady Aim** (the bow's draw is timed by the client). This mod is server-side only.

## 5b. The mixins, and what to watch on first launch

Six perks and three of the four new earning paths are reached by mixins, which is code injected
into the game's own methods rather than a published event. There are eleven in all. **The mixin config is set to fail loudly**, so if an injection point
has moved the game will refuse to load rather than quietly doing nothing.

> If the game will not start after this update, the log names the mixin that failed. Removing
> `bcmmo-0.1.0.jar` from the mods folder restores the previous state; no world data is
> touched by any of this.

| Mixin | Perk | Riskiest part |
|---|---|---|
| `FarmlandBlockMixin` | Soft Boots | none; cancels one method outright |
| `TargetingConditionsMixin` | Soft Boots | runs for every mob targeting check, so a mistake here is expensive |
| `EntityMixin` | Silent Step | swallows the step and swim game events only |
| `ItemCombinerMenuAccessor` | none of its own | reaches the two fields the anvil and smithing table inherit; nothing works without it |
| `SmithingMenuMixin` | Template Saver, Smithing experience | reads the template before the table consumes it |
| `AnvilMenuMixin` | Smithing experience | reads both inputs before the anvil consumes them |
| `FurnaceResultSlotMixin` | Smithing experience | none; pays on collection |
| `FishingHookMixin` | Fishing experience | a redirect that must hand the loot back untouched |
| `ExperienceOrbMixin` | Mending Efficiency | a redirect, which must match one call exactly |
| `BrewingStandBlockEntityMixin` | Catalysis | injects at the method's last return, and runs the stand forward again behind a guard |
| `ThrownSplashPotionMixin` | Stable Mixture | modifies a local variable found by position, which is the single most fragile injection in the mod |

**What to check, in order:**

1. The game starts and a world loads. If it does, every injection point was found.
2. Walk across wheat at Acrobatics 250 or more. The crops should survive. [Soft Boots]
3. Stand near a zombie that has not seen you. It should sometimes ignore you. [Soft Boots]
4. Walk past a sculk sensor at Acrobatics 100 or more. It should sometimes stay quiet. [Silent Step]
5. Use a smithing template. It should sometimes survive. [Template Saver]
6. Repair a Mending tool with orbs and watch the durability jump further than usual.
7. Open a brewing stand yourself, then brew. It should finish faster than three minutes twenty.
8. Throw a splash potion and stand at the edge of the cloud. The effect should be near full length.

## 5c. The four skills that can now earn (2026-12-27)

Acrobatics, Alchemy, Fishing and Smithing could not earn a single point from playing until now:
experience came only from breaking blocks and from combat, so those four could only be raised with
a command. All four now earn, on the figures their own data already carried.

| Skill | How it earns | Worth |
|---|---|---|
| Acrobatics | fall damage taken, and damage a roll or a dodge kept off you | 600, 600 and 800 per point of health |
| Alchemy | each bottle a brewing stand finishes | 60 to 1,050, adding up by what the potion is |
| Fishing | each catch, sorted into fish, treasure or junk by the data | 800, 2,000 or 200 |
| Smithing | netherite upgrades, armour trims, anvil work, and a little from smelting | 8,000 down to 1.2 per point of durability mended |

**The three refusals acrobatics lists are now enforced rather than merely described:** a pearl in
hand, being in a boat or minecart, and landing on the very spot you last landed on all pay nothing,
so a drop chamber is worthless.

**What to check:**

1. Fall ten blocks in survival and watch Acrobatics rise. Fall from the same spot again: nothing.
2. Roll a fall at Acrobatics 100 or more. It should pay more than the damage alone would have.
3. Brew a potion of strength. Alchemy should rise about 360 per bottle, more for splash or strong.
4. Catch a fish. Fishing should rise 800; a nautilus shell 2,000; a lily pad 200.
5. Repair a damaged tool on an anvil. Smithing should rise by the durability actually restored.
6. Upgrade an item to netherite. Smithing should jump by 8,000.
7. Take smelted items out of a furnace. Smithing should rise a little, and less as the level grows.

> Smelting is the only payout that fades to nothing, which is on purpose: a furnace array can start
> the skill and must never be able to finish it.

## 5d. A small bench for checking everything (2026-12-27)

One flat platform, built in a couple of minutes, that exercises every skill that can earn and every
perk that can be seen by eye. Stand somewhere flat with sky above, in creative, facing south, and
run these in order.

**The floor and the gear.**

```
/gamemode creative
/fill ~-7 ~-1 ~-7 ~7 ~-1 ~7 minecraft:stone
/give @s minecraft:diamond_sword
/give @s minecraft:diamond_pickaxe
/give @s minecraft:diamond_axe
/give @s minecraft:diamond_shovel
/give @s minecraft:diamond_hoe
/give @s minecraft:fishing_rod
/give @s minecraft:netherite_upgrade_smithing_template
/give @s minecraft:blaze_powder 16
/give @s minecraft:nether_wart 16
/give @s minecraft:glass_bottle 16
```

**The four workstations, to the east.**

```
/setblock ~3 ~ ~2 minecraft:brewing_stand
/setblock ~3 ~ ~3 minecraft:anvil
/setblock ~3 ~ ~4 minecraft:smithing_table
/setblock ~3 ~ ~5 minecraft:furnace
```

**A pool, to the south.** Five by five and open to the sky, which is what the game needs before it
will give treasure rather than junk.

```
/fill ~-2 ~-1 ~4 ~2 ~-1 ~8 minecraft:water
```

**A crop field and a sculk sensor, to the west.**

```
/fill ~-6 ~ ~-2 ~-4 ~ ~2 minecraft:farmland
/fill ~-6 ~1 ~-2 ~-4 ~1 ~2 minecraft:wheat[age=7]
/setblock ~-6 ~ ~4 minecraft:sculk_sensor
```

**A gathering strip, to the north.** Gravel, logs and crops may be placed by hand; stone may not,
for the reason in the warning below.

```
/fill ~-1 ~ ~-6 ~-1 ~ ~-2 minecraft:gravel
/fill ~0 ~ ~-6 ~0 ~ ~-2 minecraft:oak_log
```

**Two mobs, to the north-east, and then survival.**

```
/summon minecraft:zombie ~6 ~ ~-6
/summon minecraft:slime ~6 ~ ~-4
/gamemode survival
/skills hits on
```

> **Mining cannot be tested on blocks you placed.** Mining is the one skill set to natural blocks
> only, so a wall of stone you built pays nothing. Dig down into the ground instead. Every other
> gathering skill counts placed blocks, by an earlier decision.

> **An iron golem and a villager pay nothing, at every level.** They are anti-farm figures rather
> than balance ones. Use the zombie or the slime.

> **Nothing pays out in creative or spectator mode.** Every check below needs survival.

### What to do on the bench, and what should happen

| Do this | Expect |
|---|---|
| Fly up 13 and drop onto the floor | Acrobatics rises; 10 points of fall is 6,000, and a level costs 2,400 |
| Drop onto the very same block again | nothing at all: that is the drop-chamber rule |
| Step one block across and drop again | it pays again |
| Kill the slime in one blow with the sword | pays for the health it had; before 2026-12-27 a kill paid nothing |
| Hit the zombie without killing it | 12 per point of damage |
| Brew nether wart into a water bottle | Alchemy rises 60 for the bottle; a finished effect potion adds 300 |
| Fish in the pool | 800 a fish, 2,000 for treasure, 200 for junk |
| Damage the sword, then mend it on the anvil | Smithing rises by the durability actually restored |
| Upgrade something to netherite | Smithing jumps 8,000 |
| Smelt and collect | Smithing rises a little, and less as the level grows |
| Mine down into natural stone | Mining rises; build a wall and mine that instead and it pays nothing |
| Chop the logs, dig the gravel, harvest the wheat | Woodcutting, Excavation and Herbalism each rise |
| Walk across the wheat at Acrobatics 250 | the crops survive |
| Walk past the sculk sensor at Acrobatics 100 | it sometimes stays quiet |

## 6. Known deviations, already decided

- **Cripple does not scale with attack charge**, as mcMMO's does. The charge has already been
  reset by the time the game reports the hit.
- **Rhythm and Trailblazer land on whole effect steps**, because the game's effects come in whole
  steps. At level 1000 both land exactly on their intended value; below that they step rather
  than slide.
- **Super Breaker's strength does not scale with level**, only its duration does, which is how
  mcMMO works too. The strength is fixed at the exact level that breaks deepslate in one tick,
  because a weaker version of that is just a slightly faster pickaxe.
- **Double Drops refuses blocks you placed**, which also costs you a crop replanted in the same
  session. Erring against an unlimited supply is the right way round.

## 7. The forging rework and the spawner, 1 January 2027

Everything in this section is **built and unverified in play**. The three Forging perks changed
shape completely and the spawner fault was a real one in the game's own placement code, so none of
it should be trusted until it has been seen.

### Forging: Unbreaking, Efficiency, Protection

The perks no longer enchant anything on craft. They mark the piece, and the mark pays out one extra
level the first time that enchantment is actually applied.

1. `/skills set @s smithing 1000` so all three are unlocked.
2. Craft a diamond pickaxe. **Expect**: an aqua lore line reading `Forged: Efficiency +1`, a second
   reading `Forged: Unbreaking +1`, and **no enchantment on the item at all**. A glint here is a
   failure - it means the old behaviour is still running.
3. Take it to an enchanting table and get Efficiency on it. **Expect**: the level one higher than
   the table offered. If the table said Efficiency V, the pickaxe reads **Efficiency VI**.
4. Look at the lore again. **Expect**: the Efficiency line now reads `Forged: Efficiency +1
   (applied)` in dark grey, and the Unbreaking line is still aqua.
5. Put the pickaxe in an anvil with an Unbreaking III book. **Expect**: **Unbreaking IV**, and that
   line turning grey too.
6. **The one that catches the worst bug.** Repair the same pickaxe in an anvil three or four times.
   **Expect the levels not to move.** If Efficiency climbs to VII, VIII and IX, the record of which
   marks have been paid is not working and every forged tool on the server will inflate.
7. Craft a diamond chestplate and enchant it to Protection IV. **Expect Protection V.**
8. Mine stone with the Efficiency VI pickaxe. **Expect one-tick breaking**, which is the whole
   reason the bonus waits for the enchantment.

### The spawner

The item was always correct; the game refused to apply its data when the spawner was placed, because
the mob spawner is on a list of block entities only an operator may set data on.

1. `/skills set @s smithing 1000`, then craft pickaxes until one comes out with Silk Touch II - it
   is a coin toss at half of crafted digging tools, so expect to make several.
2. Find a real spawner in the world. **A spawner you placed yourself in creative will not prove
   anything**, because it has no spawn data until something sets it.
3. Break it with the Silk Touch II pickaxe. **Expect** the dropped item to be named for its mob,
   for example **Blaze Spawner**, with a lore line reading `Spawns Blaze`.
4. **The actual test.** Place it back down in survival, as a non-operator, and wait. **Expect the
   same mob.** Pigs mean the data is still being thrown away and the fix has not taken.
5. Break and replace it a second time to confirm the data survives a round trip.

### What is no longer there

- **Reforge and Disenchant are gone**, and so is all of their code. If an anvil ever offers
  anything for a piece plus an amethyst shard, something has gone badly wrong.
- **Smithing's first unlock is now at level 200**, which the pacing checker reports as eighty hours
  with nothing new. Mending Efficiency works from level 1, so the skill is not dead in that time,
  but nothing *new* arrives.

### Fishing levels four times faster

`/skills set @s fishing 1` then catch fish and watch the readout. Each level now costs 8,000 rather
than 32,000, so level 1000 is about a hundred hours of fishing rather than four hundred. Shake
arrives around fifteen hours and Magic Hunter around twenty.

## 8. Shift-click crafting, and the glint (1 January 2027)

**Built and unverified.** The fix moved where a crafted piece is marked, which touches every
crafting grid in the game, so it is worth a careful look.

1. `/skills set @s smithing 800` - all three Forging perks, no Mastery.
2. Put the ingredients for a diamond pickaxe in a crafting table and **shift-click the result**.
   **Expect** the pickaxe in your inventory to carry `Forged: Efficiency +1` and
   `Forged: Unbreaking +1`, exactly as it would from an ordinary click. This is the reported bug;
   before the fix a shift-clicked pickaxe came out bare.
3. **Craft one with an ordinary click too** and confirm it is unchanged. The fix moved the marking,
   so the path that always worked is the one most at risk of being broken by it.
4. **The duplicate-lore check.** Put ingredients in the grid and take one out and put it back
   several times before taking the result. **Expect exactly one line per enchantment.** A list that
   grows each time means marking is no longer safe to repeat.
5. **The glint.** A freshly crafted forged piece should **shimmer with no enchantment on it**. That
   is deliberate - it is how you can tell a forged tool from an ordinary one without hovering.
6. **The re-roll check**, at `/skills set @s smithing 1000`. Put pickaxe ingredients in the grid and
   jiggle one in and out ten times, watching the result slot. **Expect the Mastery outcome not to
   change** - if it had Silk Touch II it keeps it, if it had nothing it stays bare. An outcome that
   flickers means a player can re-roll it for free.
7. **Then take it and craft another.** **Expect a fresh coin toss**, not a repeat of the last one.

### What the glint cannot be

The glint colour cannot be changed per item from a server - it is a client shader and texture, and a
resource pack would change it for every enchanted item in the game. Do not spend time looking for a
setting.

## 9. The Mastery promise, and the rarity colour (1 January 2027)

**Built and unverified.** This replaces step 6 of section 8, which tested a guard that has since
been removed.

`/skills set @s smithing 1000`

1. **Put pickaxe ingredients in a crafting table and look at the result without taking it.**
   **Expect** a lore line reading `Forging Mastery: 50.0% chance of Silk Touch II or Fortune V,
   decided on craft`, and **no enchantment on the previewed item**. An enchantment visible here is
   the bug: it means the toss has already been made where the player can see it.
2. **The cycling test.** Take an ingredient out and put it back ten times, watching the result.
   **Expect the line never to change and no enchantment ever to appear.** There is nothing to cycle
   for, which is the point.
3. **Take it.** **Expect** either a Silk Touch II or Fortune V pickaxe, or a plain one, and in both
   cases **the promise line gone**. A line still promising 50% after the craft is wrong.
4. **Shift-craft five pickaxes at once** with enough materials. **Expect roughly half of them
   enchanted** - five separate coin tosses, not five identical results. Two or three is the normal
   case; five of five or none of five happens about three per cent of the time each, so repeat it
   before calling it broken.
5. **The colour.** A forged piece's **name should be aqua** in the tooltip, and the name itself
   unchanged - no renaming, just the colour. An ordinary crafted tool stays white.
6. **The glint** should still be there on a forged piece with no enchantment, from section 8.

### The one known gap

If your inventory is full when you take the result, the game drops the item on the floor after the
take and that piece keeps its unresolved promise. Pick it up and craft anything to resolve it. This
is known rather than unexpected.
