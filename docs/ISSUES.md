# Known faults

Things that are wrong and not yet fixed. Each one says what was seen, what was ruled out, and
what would settle it, so nobody has to re-derive the investigation.

---

## 1. Perk sounds are not heard in game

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
