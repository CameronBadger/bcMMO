# Known faults

Things that are wrong and not yet fixed. Each one says what was seen, what was ruled out, and
what would settle it, so nobody has to re-derive the investigation.

---

## 1. Fixed: three perk cues could not be heard (closed 1 January 2027)

**Reported:** 26 December 2026, after two rounds of sound work. **Narrowed:** 31 December, when
play confirmed that most cues are now heard and only three are not.

**Where it stands.** The sound path itself is not at fault. Dodge, Roll, level-up, unlock, Double
Drops, Vein Miner and the rest are heard in game. Momentum, Finisher and Lifesteal were not, and
all three were among the quietest cues in the file: Lifesteal at 0.4 of full volume on a bottle
being filled, Momentum at 0.7 on a chime played under the game's own hit sound, and Finisher
sharing Critical Strikes' trident impact at a lower pitch.

**What was changed on 31 December.**

- Lifesteal now uses the drinking sound at full volume with eight hearts, rather than a bottle
  filling at 0.4 with three.
- Momentum is at full volume, and sounds only while the streak is climbing - four blows and then
  quiet - rather than a whisper on every swing forever.
- Finisher has a sound of its own, a beacon switching off, instead of a lower-pitched copy of the
  sound Critical Strikes already uses.

**Closed 1 January 2027.** Play confirmed the sword and axe cues are now heard, so the louder
sounds and the sounds of their own did the job. Critical Strikes and Disarm were left alone through
all of this, because they were raised in the earlier round, and they are heard too.

The lesson worth keeping is that the sound path was never broken. Three rounds of work went into
it on the suspicion that it was, and every round found the same thing: the cues were playing and
were simply too quiet to notice under the game's own noise. A cue competing with a hit sound needs
to be at full volume or have a sound nothing else uses.

---

## 1a. The original report, kept for the record

**Reported:** 26 December 2026, after two rounds of sound work.

**Seen:** Critical Strikes, Momentum and Disarm make no audible sound in play. The first round
used the game's own critical-hit and weak-attack sounds, which could plausibly have been masked by
the identical sound the game plays on the same hit; they were replaced with a trident impact, a
rising chime, a bell and an anvil clink, which nothing in melee makes. Still nothing was heard. No
other cue has been confirmed heard either, so this may be every sound the mod plays rather than
these three.

**Ruled out:**

- *A stale jar.* The installed jar was written at 16:19 and the game started at 16:20, so the
  running copy is the current one.
- *A wrong method.* The path was read out of the game's own bytecode:
  `Feedback.sound` calls `Level.playSound(null, x, y, z, SoundEvent, PLAYERS, volume, pitch)`,
  which wraps the event as a holder and reaches
  `ServerLevel.playSeededSound`, which builds a `ClientboundSoundPacket` and broadcasts it to
  every player in range. Passing `null` as the entity excludes nobody, which is the point: a player
  is normally left out of their own sounds because the client plays those locally, and a sound the
  server decides on has nobody to play it client-side.
- *Sounds that do not exist.* Every sound name used is a field on the game's own `SoundEvents`,
  checked against the jar before use.
- *Volume.* The cues sit between 0.35 and 1.3, and the range a sound carries is at least sixteen
  blocks.

**Not ruled out:**

- The perks may not be running at all on the hits being tested. A perk that never fires and a
  perk that fires silently look identical from the outside, which is exactly what the hit readout
  exists to separate.
- Something in this build may stop the packet reaching the client, which cannot be seen from the
  code alone.

**What would settle it, in one test:** turn the readout on with `/skills hits on` — it is off
again after every restart — and hit a mob with an axe.

- A line appears and there is no sound: the perks run and the sound path is at fault.
- No line at all: the perks are not running on that hit, and the silence is a symptom rather than
  the fault.

Until that is known, no further sound work is worth doing, because there is no way to tell a fix
from a coincidence.

---

## 2. Fixed: the game refused to start with the mixins in (2026-12-26)

**What happened.** The first build carrying mixins crashed during bootstrap, before the main menu,
with:

```
Caused by: org.spongepowered.asm.mixin.transformer.throwables.InvalidMixinException: @Shadow field
player was not located in the target class net.minecraft.world.inventory.SmithingMenu.
No refMap loaded.
```

**Why.** `SmithingMenuMixin` asked for the menu's `player` and `inputSlots` fields with `@Shadow`.
The smithing menu does not declare either one: both live on `ItemCombinerMenu`, the shared
two-input-menu base that the anvil also uses. A mixin can only shadow a field that the class it
targets declares itself, so the lookup failed at load. The crash came from `Blocks.<clinit>`
because the smithing menu is loaded during the game's own bootstrap, which is why nothing else
got a chance to fail.

**The fix.** `ItemCombinerMenuAccessor`, a mixin interface on the class that does declare the two
fields, exposing each through `@Accessor`. `SmithingMenuMixin` now casts itself to that interface
and holds no shadows at all. Each accessor call compiles to the same field read the game's own
code does, so this costs nothing at runtime.

**The lesson for the next mixin.** Before writing `@Shadow`, check with `javap -p` that the field
is declared on the exact class being targeted, not merely reachable from it. Inheritance does not
count.

---

## 3. Fixed: a killing blow paid nothing (2026-12-27)

**What happened.** Swords, maces and archery appeared to pay experience only sometimes. The same
mob could pay in full one moment and nothing the next.

**Why.** Fabric's after-damage event is not fired when the damage kills. Its own code reads, in
effect, *if the victim is not dead or dying, tell the mods*, and the mod hung everything that
happens on a hit off that event. So a mob that survived a blow paid in full, and a mob that died
to the same blow paid nothing at all. At high levels a weapon one-shots most things, which is why
it looked random and why archery looked worst: a level 1000 bow kills nearly everything outright.

It was never only experience. Lifesteal, Arrow Retrieval, the critical-strike readout, Ground
Pound, Serrated Strikes and Skull Splitter all hung off the same event and all missed every kill.

**The fix.** The death event does fire, but it carries no damage figure, so there was nothing to
pay on. Every hit now records what the victim had left just before it was worked out; when a death
follows, that figure is what the blow took, because a dead mob lost all of it. The ordinary path
and the killing-blow path then run the same list of things a hit does, written once so the two
cannot drift apart.

**It also settles overkill.** Paying for health lost rather than damage dealt means a blow of
eighty on a mob with twenty left pays for twenty, so an enchanted weapon is not paid four times
over for killing a chicken.

**To check it:** in survival, kill a zombie in one blow with a diamond sword. Before the fix that
paid nothing; it should now pay for the health the zombie had.

---

## Not a fault: an iron golem pays no combat experience

**Reported 2026-12-26:** swords, axes, maces and archery appeared not to award experience when
used on a spawned-in iron golem.

**They do not, and that is the data saying so.** Every one of the four combat skill files lists

```json
"minecraft:iron_golem": 0,
"minecraft:villager": 0
```

in its target multipliers. Both pay exactly nothing, whatever the damage, at every level. They are
anti-exploit entries rather than balance figures: an iron golem farm is a classic way to turn a
combat skill into an idle one, and a villager is worse, so the figure is zero rather than small.

**There is a second reason it may pay nothing, which applies to any mob.** Nothing in this mod
pays out in creative or spectator mode, because `Perks.earns` requires survival or adventure. A
golem spawned with a spawn egg in creative therefore pays nothing twice over.

**To check combat experience properly:** in survival mode, hit a zombie with a sword and run
`/skills swords` before and after. A zombie's multiplier is 1.0 and a sword pays 12 per point of
damage, so a four-damage blow is 48 experience. Nothing else in the four combat files pays zero.

**If you want golems to pay after all,** the figure is data, not code: change the number in
`data/skills/*.json` and rebuild. Removing the entry entirely makes it 1.0, the same as a zombie,
because an unlisted mob falls back to full value.
---

## 4. Fixed: acrobatics levelled in minutes when pinned (2026-12-31)

**What happened.** A player surrounded by mobs levelled acrobatics almost as fast as they were
hit. Every incoming blow rolled Dodge separately, so five attackers meant five chances a second,
and every dodge paid for the damage it turned aside at 800 experience a health point against a
level costing 2,400. Two dodges bought a level. Standing in a mob pit was the fastest acrobatics
in the game by a wide margin.

**Why.** The skill's experience rate was set from falling, which the data itself calls an
assumption: ten health points of fall damage an hour. Being hit is a far higher-frequency source
and nothing about it is paced by the game, so the same figure per health point meant a completely
different figure per hour. Dodge also had no recovery of its own, which made being surrounded
safer than being alone against one mob.

**The fix, all of it in the data.** `data/skills/acrobatics.json` now carries:

- `cooldown_ticks: 20` on the Dodge perk - one dodge a second, so being surrounded is dangerous
  again.
- `payout_limits.dodge_success_per_hp` with `cooldown_ticks: 20` and `max_per_minute: 120`, a
  ceiling near the skill's own declared hourly rate.

The second of those is a general mechanism, not an acrobatics one. `XpTable` reads a
`payout_limits` block for any skill, and `ActionXp` enforces it for every action-paid skill at
once: a cooldown refuses a payout until enough ticks have passed, and a per-minute budget trims a
payout that would cross the ceiling rather than refusing it outright. Acrobatics is simply the
first skill to need one.

**What this costs.** Dodging now pays a steady trickle rather than a farm: about 120 experience a
minute at most, which is roughly three levels an hour against the 2.5 the skill was designed for.
Falling is untouched, and still guarded by the drop-chamber rule.
---

## 5. Mostly closed: the milestones that announced an unlock and delivered nothing

**What this is.** Every skill file carries a `milestones` list. `/skills` reads it and tells the
player, at the right level, that something has unlocked. Nothing in the mod reads it for any other
purpose, so each of those is a name and a sentence with no mechanic behind it.

**Where it stands at 31 December 2026.** Six were cleared: Greater Impact, Stone Fist and the
three Forging perks became real perks, and Safe Landing was dropped as a vanilla duplicate.
Twenty are left, in the order they are worth doing.

**Small, and only waiting to be written**

| Milestone | Skill | What it needs |
|---|---|---|
| Forester | Woodcutting 100 | plant a sapling where a felled tree stood, from the player's own stock |
| Timber Haul | Woodcutting 300 | collect what a felled tree dropped into the pack |
| Green Thumb I-IV | Herbalism 100-1000 | replant a harvested crop, consuming a seed, more reliably with level; four ranks collapse into one perk with four steps |
| Row Harvest | Herbalism 400 | a block sweep across the connected run of mature crops, which `BlockSweep` already does for ore and logs |
| Ice Fishing | Fishing 50 | melt a three-by-three hole where the bobber lands |

**Medium: a new interaction or some state to keep**

| Milestone | Skill | What it needs |
|---|---|---|
| Shake | Fishing 150 | a cast that hooks a mob and takes its held item |
| Magic Hunter | Fishing 200 | enchanted books in the treasure pool, so it waits on the treasure table |
| Tailings | Mining 150 | a per-player list of up to five voided blocks, a command to edit it, and storage that survives a restart |
| Blast Mining | Mining 600 | a long-reach ray trace from a crouched right-click, and blast damage reduction |
| Concoctions I-VIII | Alchemy 100-1000 | brewing recipes the game does not have, which means altering what a brewing stand will accept |

**Hard: a whole interface of its own**

| Milestone | Skill | What it needs |
|---|---|---|
---

## 6. Where the milestone queue stands, 31 December 2026

Twenty-six milestones announced something and did nothing. None is left. Tailings and Blast
Mining left this list on 31 December 2026, which emptied mining's milestones; Shake and Magic
Hunter left it the same day, which emptied fishing's and with it the queue. How all four work is
written up in sections 9 and 10.

Leaf Blower was the last name on this list, set aside rather than built because instant breaking
is the client's decision and the only server-side route is a Haste level that would make deepslate
instant too. **It was deleted outright on 1 January 2027** at the server owner's request, so it is
no longer announced anywhere and no longer anybody's open question.

Disenchant was on this list, became a perk and was built with Reforge on 31 December 2026, and was
then taken out again on 1 January 2027, along with Understanding the Art. See section 12.

| Dropped outright | Why |
|---|---|
| Safe Landing (Maces 120) | the game already resets fall distance on a mace smash |

**Nothing is unbuilt.** Every perk in all twelve skill files now does something in the game.

---

## 7. The one shared treasure table (2026-12-31)

`data/skills/_treasure.json` holds four weighted tiers, and both Archaeology and Treasure Hunter
roll on it. One table rather than two, deliberately: a sherd found in gravel and a sherd reeled out
of a lake are the same sherd.

| Tier | Weight | What is in it |
|---|---|---|
| Common | 640 | bone, string, flint, clay, leather, sticks, bowls, paper, rotten flesh |
| Collectible | 300 | all twenty-three pottery sherds |
| Trophy | 55 | diamond, emerald, amethyst, echo shard, gold, lapis |
| Relic | 5 | all eighteen armour trim templates, all twenty-three music discs, the heart of the sea |

The two skills differ only in how often they roll, because that is the one thing that genuinely
differs: a shovel swing takes a quarter of a second and a cast takes fifteen. Archaeology sits
between 0.3 and 1.2 per cent a block and Treasure Hunter between 5 and 25 per cent a catch, which
works out to a relic about every four or five hours either way.

The file's name begins with an underscore so the skill loader does not mistake it for a thirteenth
skill, while the build still copies it into the jar with the rest. The pacing checker skips it for
the same reason.

Every item id in it was read out of `assets/minecraft/lang/en_us.json` inside the 26.4 client jar
rather than typed from memory.
---

## 8. How Reforge and Disenchant work at an anvil (2026-12-31)

> **Both perks are gone, and so is the code.** Disenchant came out of the data on 1 January 2027
> and Reforge came out later the same day, at the owner's request - it was not needed. With neither
> left, the whole anvil-perk machinery was deleted rather than left idle: `AnvilWork`, the
> `AnvilMenuAccessor` mixin, the two entry points in `Injected`, the two sound cues, and - the part
> that matters - the injection at every exit of the anvil's result method, which ran on every slot
> change and every letter typed by anybody using any anvil. That injection was one of the three
> riskiest things in the mod and it is no longer there. What survives in `AnvilMenuMixin` is a
> single read when a result is taken, which is how smithing earns experience. Everything below is
> kept as a record of how it worked and why the anvil was the right screen for it.

**The problem.** Both perks were specified as "choose one enchantment from a list". A mod that runs
only on the server cannot put a list on the screen, so for five days this was the reason neither
was built.

**The answer.** An anvil already has everything needed: two input slots, a text box, and a price
the game itself collects. So the enchantment is chosen by typing its name into the box that would
otherwise rename the item, and the reagent in the second slot decides which of the two jobs it is.

| Left slot | Right slot | Type in the box | What happens |
|---|---|---|---|
| the enchanted piece | a plain book | the enchantment's name | that enchantment comes off onto a book in your pack; the rest of the piece is untouched |
| the enchanted piece | an amethyst shard | the enchantment's name | that enchantment rises by one, holds, or falls by one |

The name is forgiving: "Fire Aspect", "fire_aspect" and "minecraft:fire_aspect" are the same
request, and only enchantments actually on the piece are considered, so a typo matches nothing and
the anvil quietly goes back to renaming.

**Why nothing vanilla breaks.** A piece plus a plain book, and a piece plus an amethyst shard, are
both combinations a vanilla anvil has no answer for. It leaves the result slot empty, and this only
fills a slot the anvil gave up on. Anything the anvil can do itself, it still does.

**Three things that had to be got right.**

- *The result method has five exits.* An anvil leaves `createResult` by one of five returns
  depending on what it made of the inputs, and the combinations these perks use are exactly the
  ones it gives up on early. An injection at the tail alone would never have run, so this injects
  at every return - and broadcasts the change itself, because only the last of those five does.
- *The reforge is rolled on the way out, never in the preview.* The anvil rebuilds its result on
  every slot change and every letter typed. Rolling there would have let a player retype the name
  until they liked the answer. The preview states the odds in the item's tooltip and the dice are
  thrown once, when the result is collected.
- *The price is the anvil's, not ours.* Setting the anvil's own cost field is enough: its code
  takes the levels when the result is taken, refuses the result when the player cannot afford it,
  and shows the figure in the screen exactly as it does for any other anvil work.

**The one design change made while building it.** Reforge used to unlock at level 0. Below level
421 the chance of falling is higher than the chance of rising, so an unlock at 0 would have been a
button that costs experience to make your gear worse. It now unlocks at 400, where the gamble is
roughly even and improves from there. The reason is recorded in the perk's own notes.

---

## 9. Tailings and Blast Mining, the last two in mining (2026-12-31)

Both of these had sat unbuilt because each needed something the mod had never done: one needed
state that is neither a level nor a flag and still has to survive a restart, and the other needed
to reach a block well past the distance the game lets a player touch.

### Tailings: a list of block types that yield nothing

A long-running server with farms has no ore problem. It has a cobblestone problem: every dig
produces far more rubbish than product, and the rubbish has to be carried somewhere and thrown
away. Tailings lets a player name the rubbish once.

| Command | What it does |
|---|---|
| `/skills tailings` | shows the list and whether it is switched on |
| `/skills tailings add <block>` | names a type as spoil, and has to be typed twice |
| `/skills tailings remove <block>` | takes one off |
| `/skills tailings clear` | empties the list |
| `/skills tailings on` / `off` | starts or stops the voiding; the list itself is kept either way |

Three decisions are worth recording.

**The list is saved with the player file, not in a file of the mod's own.** It rides Fabric's
attachment API exactly as the levels do, which means it survives a restart, survives death, and
needed no new storage and no new mixin to persist. The record is a Java record with a codec, so
changing the list and saving it are the same act.

**Only adding asks for confirmation.** Turning the list on with something already in it asks too,
because that is also the moment destruction starts. Removing, clearing and switching off are all
safe - they can only ever stop something being destroyed - so none of them asks. The request is
remembered as its own text rather than as a flag, which is what stops a confirmation meant for
gravel being spent on diamond ore.

**Where it takes effect is the one call that turns a broken block into drops**, and specifically
the overload the game uses when a *player* breaks a block, which is the only one handed the entity
doing the breaking. Every other way a block can be destroyed goes through a different overload and
is untouched, so an explosion, a piston or another mod is never affected by anyone's spoil list.

Cancelling there also stops the block's own experience orb. For the rubble this perk exists for
there is no orb anyway; for an ore there is, and that is a deliberate consequence rather than an
oversight - a player who lists diamond ore as spoil has asked for exactly that, twice. The mod's
own experience is not affected at all, because mining is paid from the block that broke, on a
separate event, and has never had anything to do with what fell out of it.

### Blast Mining: lighting TNT from out of its reach

mcMMO's version is eight ranks of extra ore out of a blast. All eight are dropped here, for the
same reason the triple drops came off Super Breaker: this server does not need the ore. What is
kept is the part that saves a walk - crouch, point a pickaxe at a block of TNT up to a hundred
blocks off, right-click, and it lights.

The reach is the only thing that made this hard. The game stops a player's own reach at a few
blocks, so the perk traces the line of sight itself out to the perk's own distance and stops at the
first solid block, which means a charge round a corner cannot be lit and one at the end of a
straight tunnel can. Priming is then exactly what flint and steel does, in the order the game does
it: the primed entity first, then the block out from under it. The game plays the fuse and fires
its own lit-fuse event, so anything listening for one still hears it; the striker sound plays at the
player as well, because a charge a hundred blocks off may be too faint to hear and the click has to
confirm itself either way.

Crouching is what keeps this out of Super Breaker's way. Super Breaker is armed by a standing
right-click with a pickaxe at nothing; this is a crouched right-click with a pickaxe at a charge,
and when it fires, nothing else is offered the click.

**The damage reduction is deliberately narrow.** Blast Protection already softens explosions in
general, and under the no-duplication rule a perk that softened them again would be worth nothing.
This softens an explosion only when the TNT was lit by that same player, which no enchantment
distinguishes, and which is exactly the accident the perk exists to survive: a charge that went off
closer than planned. It is taken off the hit the same way Roll and Dodge take their share, by
refusing the blow and booking the remainder a tick later, because the game will let a mod refuse a
hit but not shrink one.

---

## 10. Shake and Magic Hunter, the last two in fishing (2026-12-31)

Both were built on 31 December 2026, which leaves every skill file in the mod with an empty
milestone list. Neither has been seen in the game.

### Shake, and the one real objection to it

**Axes already takes a weapon out of a mob's hand**, and the rule for this whole project is that a
perk repeating something an enchantment, a potion or another skill already does is not worth
having. That rule applies to how a thing is obtained as well as to the thing itself, so this was
the closest call in the mod so far.

It was kept because the two are genuinely different ways of doing it rather than a better and a
worse one:

| | Axes, Disarm | Fishing, Shake |
|---|---|---|
| Range | melee | the length of a cast |
| Certainty | a chance that rises with level | certain once unlocked |
| Slots | main hand only | main hand, then off hand |
| The mob | is being hit at the time | is never touched |

A player who wants a piglin's ingot without standing next to the piglin now has a way to get it,
and a player already swinging an axe has lost nothing.

**Nothing extra is charged for it.** The game already takes five points off a rod for hooking a mob
against one for a fish, which is four casts' worth of wear every time, so the perk adds no cost of
its own. A perk that charges twice for one action reads as a bug rather than as a cost.

**Which slots it reaches is a list in the skill file, not a decision in the code.** Held items only
is what the perk announces and what the file lists. Adding `head`, `chest`, `legs` or `feet` to that
list would extend it to armour with no code change at all, and that was left off on purpose: armour
stripped off a spawner farm is gear, and gear is not what this server is short of. A slot name the
game does not have is skipped quietly rather than crashing on the first cast.

**Players are never a target**, at any level. A rod that could strip another player's off hand at
twenty blocks is a different perk altogether, and not one anybody asked for.

### Where Shake hooks into the game

There is no event for a rod being reeled in with something on the end of it. The injection stands
in front of the one call that drags a hooked thing towards the player, rather than at the top of
the method, because everything deciding whether the reel happens at all - the rod still being in
hand, the owner still existing, the world being a server world - has already been decided by the
time the game reaches that call. A guard the game itself has already written cannot drift out of
step with the game. Nothing is cancelled and nothing is returned differently: the mob is still
pulled, the advancement still fires, and the rod takes the wear it always did.

### Magic Hunter

A share of what Treasure Hunter finds comes up as a randomly enchanted book instead of an item from
the table. **Instead, not as well.** Treasure Hunter alone decides how often a find happens and this
only decides what it turns out to be, so a fifth of finds becoming books also means a fifth fewer
rolls on the relic tier. That is the trade, and it is meant to be felt rather than hidden.

The book is rolled exactly the way an enchanting table rolls one, at a cost the data names, so
nothing in the code decides how good it is. The figure is 24 where a table's best is 30, which makes
a Magic Hunter book usually good and never a guaranteed top roll. A book accepts every enchantment
in the game, treasure ones included, which is the same rule the game's own fishing table plays by
and was read out of the 26.4 jar rather than assumed.

A roll that produces no enchantment at all falls back to the table, because a plain book is not a
find. The announcement is kept apart from the table's own, because a book belongs to no tier:
calling it a relic would be a lie and calling it common would be worse.

---

## 11. Fixed: placed blocks were guessed at, forgotten and leaked (2027-01-01)

**Read this first: no skill currently refuses a placed block.** All four block skills were
switched over on 31 December 2026 at the server owner's request, so the rule this section is about
is switched off everywhere. What follows fixed the machinery behind it, which was wrong in three
separate ways and is now worth trusting if it is ever switched back on - a one-word change in a
skill's file. It was worth doing anyway, because the first of the three faults was giving players
silently wrong answers wherever the flag had been on.

**Reported:** as a known limit in the code itself from the first build, and as the last open item
in section 9 of `docs/SKILL-DESIGN.md`. **Fixed:** 1 January 2027. **Not yet seen working in game.**

| Fault | What it did | What it does now |
|---|---|---|
| It guessed | marked wherever a player aimed a block item, placed or not | marked from the game's own placement code, after it has already succeeded |
| It forgot | every mark was lost on restart, so Monday's wall paid full price on Tuesday | marks ride the chunk and are saved with it |
| It leaked | every mark ever made sat in one set per dimension for the life of the server | a chunk's marks unload with the chunk, and an untouched chunk stores nothing |

The first of those was the one that could be felt. A click with a block item that placed nothing -
against a chest, into a space already full, with a face that does not take a block - still left a
mark, and the next person to break that spot got no experience for it and no reason why. That is a
silent wrong answer, which is worse than a missing feature.

**Where the mark is written.** Fabric still has no "a block was placed" event, which is what sent
the first version guessing. There is, however, exactly one method the game calls to put a placed
block into the world, and it returns whether that worked, so there is nothing left to guess about.
The position is read off the context the game has already corrected, which is the position the
block now occupies rather than the one the player clicked. One class in the game overrides that
method - the item behind tall grass and double flowers - and it calls this one for the lower half
and returns its answer, so it is covered without a second injection. That was read out of the 26.4
jar rather than assumed.

**Where the marks are stored.** On the chunk, through the same attachment mechanism the levels and
the Tailings list already use, which means they are written into the chunk's own save data by code
that is not this mod's. No new file, no new format, nothing to migrate, and a chunk that has never
been built in carries nothing at all. Section 9 of the design document asked for per-chunk storage
and a mixin into placement; this is both, and that item is now closed.

**One unchecked step remains, deliberately.** Chunks are made attachment targets by the attachment
API's own mixins rather than by an interface the compiler can see, so the cast to reach them cannot
be checked at build time. It is checked at run time on the first block anybody places, which is
early and loud rather than late and quiet.

**The break path was kept cheap.** It is asked on every block every player breaks, so it reads the
chunk's marks without creating them - confirmed by disassembling the attachment API, whose plain
read returns nothing rather than falling back to the initializer. A chunk nobody has built in is
therefore never written to merely because somebody mined in it.

---

## 12. Renamed to bcMMO, and four skills rebalanced (2027-01-01)

All at the server owner's request, on one day. **None of it has been seen in game.**

### What changed in the data

| Skill | Change |
|---|---|
| Woodcutting | Leaf Blower deleted outright; Forester moved from 100 to 200, off Rhythm's level |
| Herbalism | a level costs 25,000 rather than 30,880 |
| Smithing | Disenchant and Understanding the Art removed; the seven that remain respread |

Smithing's ladder is now 1, 150, 300, 450, 600, 800, 1000. Template Saver gained an unlock at 150,
which it never had: before this it was worth a useless two per cent from level one. Reforge moved
from 400 to 450, which also suits it, because below about level 421 a reforge is more likely to
fall than to rise.

**Removing a perk took no code change**, and that is the point of the skill files. Both removed
perks read their figures from the data and both were written to do nothing when the data does not
name them, so the machinery is intact and idle. Putting either back is a data change.

**Herbalism now levels about a quarter faster than the other eleven**: roughly 3.1 levels an hour
against 2.5, and level 1000 at about 324 hours rather than 400. This is a deliberate exception to
the one-pace rule rather than a drift, and it is written in the file beside the figure.

The pacing checker now raises one warning, which is not a fault: Green Thumb reaches its ceiling
after 324 hours rather than 400. That ceiling is one hundred per cent, reached at level 1000 by
design; the faster levelling simply brings level 1000 forward.

### What the rename did and did not touch

The mod, the jar, the package, the entrypoint class, the mixin config and every document are now
bcMMO. Bare *mcMMO* was left alone everywhere, because throughout this repository it means the
original Bukkit plugin this one is modelled on, not this project.

**One thing was deliberately not renamed: the namespace every saved value is filed under.** It
still reads `mcmmo_fabric`, and it has to. That string is written into player files and chunk data
for four things - levels, the Tailings spoil list, the placed-block marks and the progress display.
Renaming it would not rename anybody's saved levels; it would hide them, and every player would log
in at zero. A cosmetic rename is not worth a wipe. It is commented at each of the four places it is
written, and the constant that holds it is now called `DATA_NAMESPACE` rather than being confused
with the mod id, which did change.

**The old jar had to be removed from the mods folders by hand.** It carries a different mod id, so
leaving both in place would load this mod twice and register the same saved data twice. The build
script does not install anything, so this is a manual step either way.

---

## 13. Why a dropped spawner came back empty, and the forging rework (2027-01-01)

Two faults and one redesign, all in smithing, all reported from play on 1 January.

### The spawner dropped empty, and the item was never the problem

**Reported.** A spawner taken with Silk Touch II dropped as what looked like an empty spawner.

**The item was correct all along.** Silk Touch II saves the block entity onto the item exactly as
the game saves it to disk, and that part worked. The game then threw the data away on the way back
into the world.

**The cause, read out of the game's own bytecode.** `BlockItem.updateCustomBlockEntityTag` asks the
block entity type whether `onlyOpCanSetNbt()`, and for those types it applies saved data only when
the placing player `canUseGameMasterBlocks()` - creative, with operator permissions. Six types
answer yes, and they are command blocks, lecterns, signs, hanging signs, the trial spawner, and the
mob spawner. So on a survival server nobody could ever place a spawner with its data intact: the
data sat unread on the item and a default spawner went into the ground, which spawns pigs.

**The fix.** A redirect answers that one check as though the mob spawner were not on the list.
Every other type still answers for itself. It does mean any player may place a spawner carrying
data rather than only an operator, which is the mechanic working as intended - the only way to hold
such an item here is to have earned Forging Mastery and enchanted a pickaxe to Silk Touch II.

**Worth knowing for next time.** This was invisible from the outside because a spawner item with
data looks exactly like one without: the game displays nothing about its contents. The report was
"it drops empty" and the truth was "it is placed empty", and those have different causes. The label
described below is what makes the difference visible.

### A spawner item now says what it spawns

A player holding two spawners could not tell a blaze from a skeleton, or either from a genuinely
empty one. The dropped item is now named for its mob - "Blaze Spawner" - with a lore line saying
the same. Both are plain item data that a vanilla client renders unaided, which matters because
this is a server-side mod. The name is read from the tag the game itself just wrote, so what the
label claims and what the item carries cannot disagree.

### Forging: Unbreaking, Efficiency and Protection were the wrong shape

**Reported.** "You are automatically enchanting them with level 1 for each."

**That is exactly what they did,** and it was wrong twice over. It handed out an enchantment nobody
chose, and level one of anything is nearly worthless, so six hundred levels of smithing bought an
Unbreaking I pickaxe. There was a third fault nobody had hit yet: the anvil clamps every
enchantment to its natural maximum, so a bonus written into the enchantment would have been thrown
away the first time the piece was repaired.

**The data had said so from the start.** `smithing.json`'s implementation notes read: "the Forging
bonus must be stored apart from the enchantment and reapplied after any anvil operation." The note
was written as a design intention and the code had never done it. As of today it does.

**What happens now.** A crafted piece carries a *mark* rather than an enchantment, listing the
enchantments that will land one level higher than the game allows, **when they are eventually put
on**. A forged pickaxe enchanted to Efficiency V comes out at VI. The mark costs nothing until it
is redeemed and it survives the anvil, because it is not an enchantment.

**Where it is redeemed, and why two places.** There are two ways an enchantment reaches an item and
they do not share a path. The enchanting table goes through `ItemStack.enchant`, which calls
`EnchantmentHelper.updateEnchantments`. The anvil does not: it builds the finished list itself and
hands it to `EnchantmentHelper.setEnchantments`. Hooking one would have silently missed the other,
and the anvil is the likelier of the two for a book.

**Three guards, none optional.**

- **Paid once.** Which marks have been redeemed is recorded on the item. Without that the bonus
  would be paid again every time the anvil recomputed its output, and the anvil recomputes on every
  click, so a pickaxe would climb a level each time its owner opened one.
- **One past the maximum, never more.** Efficiency V becomes VI and stops. An Efficiency VI from
  any other source is left exactly as it is and never lowered.
- **No re-entry.** Writing the raised level is itself an enchantment write, which would call the
  same code again.

**The lore line is rewritten when the mark is spent,** from "Forged: Efficiency +1" to the same
with "(applied)" after it, because a piece still promising a bonus it has already paid is telling
its owner something untrue. Only the exact line the mod wrote is replaced, matched on its text, so
a name the player gave the item is left alone.

**Forging Mastery is deliberately unchanged** and still enchants on craft. Silk Touch II and
Fortune V are whole levels past the maximum rather than one step up from whatever a player manages,
so there is nothing to wait for.

---

## 14. Fixed: shift-clicking a crafted item skipped the forging mark (2027-01-01)

**Reported.** "When crafting, if you hold shift to remove the item from the crafting grid it skips
being" - the message was cut off, but the diagnosis had already landed on the same thing and the
owner confirmed it: the item never gets its attributes, because it has moved to the inventory
before they are applied.

**The cause, read out of the game's own bytecode.** `InventoryMenu.quickMoveStack` does this, in
this order:

1. `moveItemStackTo(stack, 9, 45, true)` - the crafted item is distributed into the inventory, and
   the source stack is drained as it goes.
2. `slot.onQuickCraft(...)`.
3. `slot.onTake(player, stack)` - with the stack from step 1, now empty or nearly so.

The mod marked the piece in `onTake`, on the assumption that the stack handed over there is the one
the player walks away with. **That is true of an ordinary click and false of a shift-click.** With a
click the same object ends up in the player's hand; with a shift-click the object is a spent husk
and the real items are already elsewhere. `Forged.mark` saw an empty stack, returned immediately,
and the player got an unmarked tool.

The mixin's own documentation asserted the false premise - "the stack handed in is the very stack
the player is now holding" - which is the sort of comment that stops anybody looking.

**Why it could not be fixed where it was.** There is no hook that runs once per craft before the
move, because for a shift-click the move is the first thing that happens. Anything that edits the
item has to already be on the item.

**The fix.** Marking moved to `CraftingMenu.slotChangedCraftingGrid`, which is where a grid works
out what its result should be. The small grid in the inventory and the crafting table both call it,
so one injection covers every crafting grid in the game, and the mark is on the stack before
anything can move it.

**Two consequences, both handled.**

- **It runs on every change to the grid**, not once per craft, so marking had to become safe to
  repeat. It now skips an enchantment already granted and skips a lore line already present;
  without that the lore gained a duplicate line on every keystroke.
- **Forging Mastery's coin toss is not repeatable**, and rolling it on every grid change would let
  a player re-roll Silk Touch II by taking an ingredient out and putting it back - the same free
  re-roll the old anvil code was careful to avoid. The outcome is now remembered against the player
  until the result is taken: jiggling the grid gets the same answer, and taking the result clears
  it so the next craft is a fresh toss.

**What stayed behind.** `ResultSlot.onTake` still fires the cue and clears the remembered roll.
Neither needs to edit the item, which is why they can live with a spent stack.

### Forged pieces now look different, and what that could not be

The owner asked whether a forged piece could be given a different appearance, and specifically
whether the enchantment glint could be a different colour.

**The glint colour cannot be changed, and not for want of trying.** It is not an item property at
all: it is a client-side shader, `glint.fsh` and `glint.vsh`, over a client-side texture,
`enchanted_glint_item.png`, with the variant chosen by a client render enum. A resource pack can
recolour it, but it would recolour it for every enchanted item in the game, and this is a
server-side mod that must work with a vanilla client.

**What can be done from the server, and now is.** A forged piece leaves the grid with no
enchantment, so until now it looked exactly like an ordinary one and a player had to hover to see
the lore. It now carries a forced glint, so it shimmers across the room before it has been enchanted
at all. That is a plain item property which a vanilla client renders unaided.

**One more option, not taken.** An item's rarity is also a plain property, and it decides the colour
of the item's name in the tooltip: setting it would turn a forged pickaxe's name aqua or light
purple. It is a one-line change and is left undone because it is a matter of taste rather than
correctness, and a purple iron pickaxe may not be wanted.

---

## 15. Fixed: Forging Mastery could be re-rolled from the crafting grid (2027-01-01)

**Reported, hours after section 14 moved the marking into the grid.** "The attribute is applied
before the item is crafted and can be seen in the crafting grid. So if the player does not want a
particular kind they can just remove the items and keep cycling until they get one they want."

**This was my fault and it was the predictable one.** Moving the marking into the grid fixed
shift-clicking, and in the same move it put a *decided* coin toss somewhere the player could look at
it before committing. A guard was written against re-rolling by jiggling the grid - the outcome was
remembered against the player until the result was taken - but that guard only held for the same
item type in an unbroken sequence, and it was the wrong shape anyway. The honest problem is not
"how do I stop them cycling"; it is that nothing decided should be visible before the player has
committed.

**The owner's answer is better than the guard, and it is what was built.** The grid shows the odds
and decides nothing:

> Forging Mastery: 50.0% chance of Silk Touch II or Fortune V, decided on craft

The toss is made once the piece has actually been crafted, at which point there is nothing left to
cycle. The promise line is then removed, win or lose, because a piece still advertising a fifty per
cent chance after the chance has been taken is telling its owner something untrue.

**Where the toss happens, given section 14.** Not on the stack handed to the take - a shift-click
has already emptied that one. It looks for the promise on what the player now holds: every
inventory slot, plus the stack on the cursor. That turns out to be more correct as well as
necessary, because **shift-crafting five pickaxes is now five independent coin tosses** rather than
one answer copied five times, which is what the old arrangement would have given.

**One narrow case, stated rather than hidden.** If the inventory is full when the result is taken,
the game drops the item on the floor *after* the take, so a dropped piece keeps its promise and is
not resolved at that moment. It self-heals: the resolution sweeps everything the player is holding,
so picking the piece up and crafting anything resolves it. Worth knowing rather than being surprised
by an uncashed promise.

### Forged pieces are now coloured, and the name is left alone

The owner asked for the rarity colour and for the item's name to be left as it is. Those are the
same setting: rarity only tints the name the item already has and never renames anything, so
setting it does exactly what was asked and nothing more. Forged pieces are RARE, which is the game's
aqua and matches their lore lines; every ordinary tool is COMMON, so a forged one stands out in a
full chest.

This is in addition to the forced glint from section 14, not instead of it. The glint is visible
across the room and the colour is visible in a list, and between them a forged piece never has to be
hovered over to be recognised.
