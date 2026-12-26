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
