# What every skill does

The twelve skills, what raises each one, and exactly what every level unlocks.

**Generated from the files in `data/skills/`, which are the only place any of these numbers
live.** The value column is computed by the same formula the mod itself uses, so this page and
the game cannot drift apart. If a figure here ever disagrees with the game, the file is right
and this page is stale - regenerate it rather than editing it.

**There is no level cap.** Every value is quoted at the level it unlocks and again at level
1000, which is the level the pacing is built around. Past 1000 a perk either holds at its last
rank or keeps creeping up a slow tail forever.

In game, `/skills` prints your own levels and `/skills hits on` adds a running commentary of
every perk that fires, which is the quickest way to see whether something is working.

## The twelve at a glance

| Skill | What raises it | XP a level | First unlock |
|---|---|---|---|
| **Mining** | breaking stone and ore with a pickaxe | 90,000 | level 1 |
| **Excavation** | digging with a shovel | 67,500 | level 1 |
| **Woodcutting** | felling logs with an axe | 40,000 | level 50 |
| **Herbalism** | harvesting crops and plants | 30,880 | level 1 |
| **Fishing** | reeling in a catch | 32,000 | level 1 |
| **Smithing** | crafting, smelting and anvil work | 2,800 | level 1 |
| **Alchemy** | brewing | 4,800 | level 1 |
| **Swords** | damage dealt and kills with a sword | 2,320 | level 1 |
| **Axes** | damage dealt and kills with an axe | 2,320 | level 1 |
| **Maces** | damage dealt and kills with a mace | 1,960 | level 1 |
| **Archery** | damage dealt and kills with a bow or crossbow | 2,720 | level 1 |
| **Acrobatics** | surviving falls and being hit | 2,400 | level 1 |

One level is meant to be the same amount of work in every skill: roughly twenty-four minutes of
doing nothing else, which puts level 1000 at about four hundred hours of total play.

---

## Mining

> Breaking stone and ore with a pickaxe. Rebuilt around saving time and removing chores rather than producing more ore, which this server does not need.

**Raising it.** 90,000 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: measured, then corrected in play.

| XP a block | What |
|---|---|
| 7777 | ancient debris |
| 3600 | deepslate diamond ore |
| 2400 | diamond ore |
| 1900 | deepslate copper ore, deepslate gold ore |
| 1700 | deepslate emerald ore |
| 1400 | copper ore, deepslate lapis ore |
| 1300 | deepslate iron ore, gold ore, nether gold ore |
| 1000 | emerald ore |
| 900 | deepslate redstone ore, iron ore |
| 800 | lapis ore |
| 700 | deepslate coal ore |
| 600 | redstone ore |
| 500 | amethyst block |
| 400 | budding amethyst, calcite, coal ore |
| 300 | nether quartz ore |
| 150 | obsidian |
| 55 | blackstone |
| 40 | basalt |
| 30 | deepslate |
| 15 | andesite, diorite, end stone, granite, netherrack, stone |
| 10 | tuff |

**Fades as the skill grows:** netherrack is worth half at level 200; stone is worth half at level 300.

**A block you placed pays in full, the same as a natural one.**

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Vein Miner | 2 to 64 blocks |
| **50** | Prospector | 4 to 10 block radius |
| **50** | Super Breaker *(active ability)* | 3 to 22 sec, 240 sec cooldown |
| **150** | Tailings | 5 block types |
| **400** | Stone Fist | on, from here up |
| **600** | Blast Mining | 100 blocks of reach |

**Super Breaker** (level 50) - Haste IX while it lasts, enough to break deepslate instantly with an Efficiency V pickaxe. mcMMO's triple drops are removed: this server does not need the ore.

> Armed by: Right-click with a pickaxe while looking at nothing to arm it, then break a block with that pickaxe. Then it lasts 3 to 22 sec and cannot be used again for 240 seconds.

**Vein Miner** (level 1) - One swing takes the whole connected vein. The number is how many blocks it may take.

> Never passes 256 blocks, whatever your level. Past this the server visibly stalls while resolving the break, the same failure as Tree Feller.

**Prospector** (level 50) - Breaking plain stone says in words what ore lies within reach: which kinds and how much of each, never where. It is not x-ray, it marks nothing and it highlights nothing, so a vein still has to be found by digging; it only says whether digging here is worth the time. No vanilla mechanic tells a player this, which is why it duplicates nothing. It reports at most once every five seconds, so a long dig is not a wall of text.

> Never passes 16 block radius, whatever your level. Past sixteen blocks the scan crosses chunk borders that may not be loaded, and a report that is sometimes wrong is worse than a smaller one that is always right.

**Tailings** (level 150) - Name up to five block types as spoil and mining one yields nothing at all: no item on the floor, nothing in the pack, and no experience orb from the block itself. The skill still pays, so voiding cobblestone levels Mining exactly as keeping it would. It is off until switched on, and adding a type asks for the same command twice, because the list destroys and a destroyed block cannot be fetched back. Nothing in the game does this: a hopper into lava needs building and still has to be walked to, and a bundle only delays the problem. Edited with /skills tailings.

**Stone Fist** (level 400) - A stone-tier block broken bare-handed drops what it would have dropped for a stone pickaxe. Nothing about the speed changes, and that is the point: the perk saves a tool swap and a tool's durability while shaping a build, it does not mine anything faster. Blocks needing iron or better are excluded, so it is never a way past a tool requirement.

**Blast Mining** (level 600) - Crouch and right-click with a pickaxe while looking at a block of TNT and it lights, at up to a hundred blocks, through clear line of sight. mcMMO's eight ranks of extra ore are dropped outright: this server does not need the ore, it needs to not walk back down the tunnel. The damage reduction is deliberately narrow, and applies only to TNT this player lit themselves, because Blast Protection already covers explosions in general and a perk that duplicated it would be worth nothing. Nothing vanilla lights TNT at range: a lever needs redstone run to it and a bow needs a clear arc and a fire arrow.

---

## Excavation

> Digging with a shovel. Nothing was added to mcMMO here. The whole value of the skill is the treasure table, which is rewritten from junk into collectibles.

**Raising it.** 67,500 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: measured, then set against mining.

| XP a block | What |
|---|---|
| 90 | muddy mangrove roots |
| 80 | mud |
| 60 | rooted dirt |
| 40 | clay, coarse dirt, dirt, grass block, gravel, mycelium, podzol, red sand, sand, snow block, soul sand, soul soil |
| 20 | snow |

**A block you placed pays in full, the same as a natural one.**

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Archaeology | 0.3 to 1.2 % chance |
| **50** | Giga Drill Breaker *(active ability)* | 3 to 22 sec, 240 sec cooldown |

**Giga Drill Breaker** (level 50) - A temporary Efficiency +5 on the shovel, near-instant digging, and three treasure rolls per block instead of one.

> Armed by: Right-click with a shovel while not looking at a block to arm it, then break a block. Then it lasts 3 to 22 sec and cannot be used again for 240 seconds.

**Archaeology** (level 1) - The chance that a dug block turns up something from the shared treasure table in data/skills/_treasure.json. mcMMO's eight ranks gated which tier of its table was reachable; this does not, because the tiers here carry weights instead, and a weight says the same thing more honestly. A relic is one find in two hundred at every level, which is about five hours of solid digging; what the level buys is how often you find anything at all.

> Never passes 2 % chance, whatever your level. Digging is the fastest block-breaking in the game. Past two in a hundred the ground stops being ground and becomes a loot pinata.

---

## Woodcutting

> Felling trees with an axe. The only skill whose ability breaks hundreds of blocks at once, so its limits matter more than its bonuses.

**Raising it.** 40,000 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: measured, then doubled.

| XP a block | What |
|---|---|
| 100 | mangrove log, shroomlight |
| 90 | acacia log, birch log, cherry log, oak log |
| 80 | dark oak log, jungle log, mushroom stem, pale oak log, spruce log |
| 70 | brown mushroom block, red mushroom block |
| 35 | crimson stem, warped stem |
| 10 | mangrove roots |

**A block you placed pays in full, the same as a natural one.**

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **50** | Tree Feller *(active ability)* | 3 to 22 sec, 300 sec cooldown |
| **100** | Forester | 100 % chance |
| **100** | Rhythm | 1 to 4 levels |
| **150** | Leaf Blower | *announced, not built* |
| **300** | Timber Haul | on, from here up |

**Tree Feller** (level 50) - Fells a connected tree in one swing. The axe takes durability damage in proportion to the blocks felled.

> Armed by: Right-click with an axe while not looking at a block to arm it, then break a log. Then it lasts 3 to 22 sec and cannot be used again for 300 seconds.

**Rhythm** (level 100) - Breaking a log grants a short Haste buff, refreshed on each log. A log is hardness 2.0, so instant breaking needs a mining speed of 60. An Efficiency V diamond axe reaches 34 and netherite 35; Haste III takes those to 54 and 56, and only Haste IV reaches 61 and 63. Haste IV cannot be obtained in vanilla.

**Forester** (level 100) - Flat once unlocked, which is why it carries one rank and no ceiling: the rank is the ceiling. A tree taken by Tree Feller plants itself again where it stood, from a sapling in your own pack. It costs the sapling, so nothing is made out of nothing; what it saves is the walk back and the aim. Nothing is planted if the ground will not hold it or if you are out of saplings.

**Timber Haul** (level 300) - What a felled tree dropped goes into your pack instead of lying around the stump. Nothing extra is produced and nothing is lost: anything that will not fit stays on the ground, because a full inventory is not a reason to delete a log. It also takes dozens of item entities off the server a few ticks after a big tree comes down, which on a server with tree farms is not a small thing.

**Leaf Blower** (level 150) - **announced and not built.** Leaves and other non-wood tree parts break instantly while holding an axe. No experience is granted for them. Copied unchanged from mcMMO.

---

## Herbalism

> Harvesting crops and plants. The one gathering skill that keeps its double drops, because several plants genuinely cannot be farmed.

**Raising it.** 30,880 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: measured, then doubled.

| XP a block | What |
|---|---|
| 400 | pitcher plant, torchflower |
| 300 | wither rose |
| 250 | spore blossom |
| 120 | chorus plant, glow lichen |
| 80 | brown mushroom, glow berries, red mushroom |
| 60 | lily pad, nether wart, pink petals, sea pickle |
| 50 | beetroots, carrots, potatoes, sweet berry bush, wheat |
| 40 | cocoa, melon, pumpkin |
| 30 | cactus, sugar cane |
| 10 | bamboo, dead bush, vine |
| 5 | fern, short grass |

**Fades as the skill grows:** bamboo is worth half at level 50; short grass is worth half at level 50; sugar cane is worth half at level 150; wheat is worth half at level 200.

**A block you placed pays in full, the same as a natural one.**

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Double Drops | 0.1 to 100 % chance |
| **1** | Farmer's Diet | 1 to 5 health points |
| **50** | Green Terra *(active ability)* | 3 to 22 sec, 240 sec cooldown |
| **100** | Green Thumb | 40 to 100 % chance |
| **400** | Row Harvest | 16 to 32 blocks a swing |

**Green Terra** (level 50) - Triple drops while active, and interacting with dirt or dirt path converts it to grass. Kept for its terraforming value.

> Armed by: Right-click with a hoe while not looking at a block to arm it. Then it lasts 3 to 22 sec and cannot be used again for 240 seconds.

**Double Drops** (level 1) - Copied from mcMMO. Kept despite the no-yield rule because flowers, rare plants and decorative growth cannot be farmed. Past 100% the overflow cascades into triples.

**Farmer's Diet** (level 1) - Extra hunger points restored when eating. mcMMO's five ranks, unchanged.

**Green Thumb** (level 100) - A crop harvested at full growth plants itself again, taking one seed out of your pack to do it. mcMMO's four ranks are kept as the four steps of one chance, because four names for one mechanic is four unlock messages for the same thing. It only ever replants what was already there, so a wheat field stays a wheat field.

> Never passes 100 % chance, whatever your level. A chance cannot exceed certainty.

**Row Harvest** (level 400) - Breaking one fully grown crop takes the whole connected run of the same crop with it, and Green Thumb replants every one of them on the way through. This is the perk that turns a farm into a single swing instead of a hundred, which is the whole reason herbalism is on this server. Only fully grown crops are taken, so a mixed-age bed is never flattened.

> Never passes 48 blocks a swing, whatever your level. The sweep behind this reaches twenty-four blocks and no further, so a larger figure would be a promise the code cannot keep.

---

## Fishing

> Fishing was only ever about novelty rather than materials, so mcMMO's set survives almost untouched. Master Angler is the one cut: it is the Lure enchantment.

**Raising it.** 32,000 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: assumed.

| XP an action | What |
|---|---|
| 2000 | treasure caught |
| 800 | fish caught |
| 200 | junk caught |

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Treasure Hunter | 5 to 25 % chance |
| **50** | Ice Fishing | 1 block radius |
| **150** | Shake | 100 % chance |
| **200** | Magic Hunter | 10 to 20 % chance |

**Treasure Hunter** (level 1) - The chance that a catch brings something from the shared treasure table up with it, on top of whatever the game's own fishing table already gave. It is a far higher chance than Archaeology's because a cast takes fifteen seconds and a shovel swing takes a quarter of one; the two work out to a relic about every four or five hours either way, which is the point of sharing one table.

> Never passes 30 % chance, whatever your level. Past this the rod stops being a rod and becomes a slot machine.

**Ice Fishing** (level 50) - The bobber melts a hole in ice where it lands, so a frozen lake can be fished without digging it open first. Copied from mcMMO unchanged. It melts to water rather than to air, so the hole is fishable the moment it appears, and in a cold biome it freezes over again on its own.

**Shake** (level 150) - Hook a mob and whatever it is holding comes loose. Axes already take a weapon out of a mob's hand, so this is deliberately the other way of doing it rather than a better one: Axes is a chance, in melee, on the main hand alone, while this is certain, at the length of a cast, and reaches the off hand too. The cost is already charged by the game, which takes five points off the rod for hooking a mob against one for a fish, so nothing extra is taken here. Mobs only, never players.

**Magic Hunter** (level 200) - A share of what Treasure Hunter finds comes up as a randomly enchanted book instead of an item from the table. Instead, not as well: the rate of finds is Treasure Hunter's and this only changes what they turn out to be, so a fifth of finds becoming books also means a fifth fewer rolls on the relic tier. That is the trade, and it is meant to be felt.

> Never passes 20 % chance, whatever your level. Past a fifth the treasure table stops being a treasure table and becomes a book press.

---

## Smithing

> Repair and Smithing merged into one skill. Its job: everything you make, mend and improve. Its identity: gear you make yourself beats gear you trade for.

**Raising it.** 2,800 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: assumed.

| XP an action | What |
|---|---|
| 8000 | netherite upgrade |
| 3000 | apply armour trim |
| 900 | combine enchanted items |
| 700 | apply enchanted book |
| 10 | smelt one item |
| 1.2 | anvil repair per durability point |
| 0 | craft anything |

**Fades as the skill grows:** smelt one item is worth half at level 200.

**Pays nothing at all:** repeated trivial repair.

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Mending Efficiency | 0.1 to 100 % |
| **1** | Template Saver | 0.33 to 76.92 % chance |
| **100** | Forging: Unbreaking | on, from here up |
| **200** | Disenchant | 5 to 2 levels per rank of the enchantment |
| **400** | Forging: Efficiency | on, from here up |
| **400** | Reforge | 24 to 60 % chance |
| **600** | Understanding the Art | 1.8 to 3 extra XP an item |
| **800** | Forging: Protection | on, from here up |
| **1000** | Forging Mastery | 50 % chance |

**Mending Efficiency** (level 1) - Each experience orb that Mending consumes restores more durability. This matters precisely because vanilla experience is the one thing still scarce here.

> Never passes 300 %, whatever your level. Four times the durability per orb makes experience effectively free for repair, which removes the only economy this server has left.

**Template Saver** (level 1) - Chance to keep a smithing template when it is consumed. The asymptotic curve is correct here and nowhere else in this mod: a probability genuinely cannot pass 100%, so approaching it forever is the right shape. Level 300 gives 50%, level 900 gives 75%, level 2700 gives 90%.

> Never passes 100 % chance, whatever your level. A chance cannot exceed certainty.

**Forging: Unbreaking** (level 100) - One extra level of the enchantment on anything you craft that can wear out, granted the moment it leaves the crafting grid and past the level the game would otherwise allow. Unbreaking I on a fresh tool is small, and an anvil can still take it the rest of the way. What it buys is a reason to craft at all. Trading and looting are untouched, which is the whole point: this is what crafting buys that a villager cannot sell.

**Disenchant** (level 200) - At an anvil: the enchanted piece in the left slot, a plain book in the right, and the enchantment's own name typed into the rename box. Take the result and that one enchantment comes off the piece and arrives in your pack as an enchanted book, at the level it was. Everything else on the piece stays exactly where it was, which is the whole difference between this and a grindstone: the grindstone strips the lot and hands back nothing but experience. The figure here is the price in experience levels for each level of the enchantment being pulled, and it falls as the skill grows, which is what the level buys. It descends through its ranks rather than climbing, so it carries no hard stop: a ceiling takes the lower of the two and would pin the price to the ceiling instead.

**Reforge** (level 400) - At an anvil: the enchanted piece in the left slot, an amethyst shard in the right, and the enchantment's own name typed into the rename box. The anvil then quotes a price in experience levels, three times the level being attempted, so Efficiency IV to V costs fifteen. Take the result and that one enchantment rises by one, holds, or falls by one. Nothing else on the piece is touched, it never passes the enchantment's natural maximum, and it never destroys it outright. The number here is the chance it rises; the chance it falls runs from 40 per cent down to 5 across the same range, and the two figures are fall_chance_at_zero and fall_chance_at_1000 rather than a curve, because a curve in this file only ever climbs. It unlocks at 400 rather than at 0, which is a change made on 31 December 2026 when it was finally built: below level 421 the chance of falling is higher than the chance of rising, so an earlier unlock would have been a button that costs experience to make your gear worse. 400 is where the gamble becomes roughly even, and it improves from there. The outcome is rolled when the result is taken, not when it is previewed, so retyping the name is not a way to re-roll it.

> Never passes 85 % chance, whatever your level. Reforge must stay a gamble. Near-certain success turns it into a button that maxes every enchantment given enough time.

**Forging: Efficiency** (level 400) - One extra level of the enchantment on a crafted pickaxe, axe, shovel or hoe, granted the moment it leaves the crafting grid and past the level the game would otherwise allow. This is the one with teeth. Breaking stone in a single tick needs a mining speed of 45. A diamond pickaxe at Efficiency V reaches 34 and netherite 35, so neither gets there; at Efficiency VI diamond reaches exactly 45 and netherite 46. A crafted pickaxe can therefore instant-break stone and a traded one never can. Trading and looting are untouched, which is the whole point: this is what crafting buys that a villager cannot sell.

**Understanding the Art** (level 600) - Extra vanilla experience for every item taken out of a furnace, on top of what the furnace already owed. mcMMO's Smelting sub-skill in one line, kept because experience really is scarce on this server and smelting is the one chore nobody minds doing.

> Never passes 6 extra XP an item, whatever your level. A furnace array is a patient thing. Past six points an item it out-earns a mob farm, and experience is meant to be scarce here.

**Forging: Protection** (level 800) - One extra level of the enchantment on crafted armour, granted the moment it leaves the crafting grid and past the level the game would otherwise allow. The last of the three and the most expensive, because armour is the slot a player is least willing to replace. Trading and looting are untouched, which is the whole point: this is what crafting buys that a villager cannot sell.

**Forging Mastery** (level 1000) - The last thing smithing has to offer. Half of crafted digging tools leave the grid with one of two things the game will not otherwise give: Silk Touch II, or Fortune V. Which one is a coin toss, and the game treats the two as mutually exclusive anyway, so a tool is one or the other for life. Fortune V averages 3.14 drops an ore against Fortune III's 2.20, which is 43 per cent more and comfortably short of double; those figures come from the game's own ore_drops formula, where the multiplier is a uniform roll from one to the level plus one with the bottom two outcomes both counting as one. Silk Touch II is the more interesting of the two: at that level a tool can take a monster spawner out of the ground, and the spawner it drops keeps its own spawn data, so it still spawns whatever it spawned before. That threshold is spawner_silk_touch_level here rather than buried in the code, because it is exactly the kind of number a server owner will want to change.

> Never passes 50 % chance, whatever your level. Half is the figure. A certainty would make every crafted pickaxe the best pickaxe, and the coin toss is what makes a good one worth keeping.

---

## Alchemy

> Brewing. One of only three skills that survives this server almost unchanged, because potions were never about materials. Batch Brewing was cut as a yield perk in disguise.

**Raising it.** 4,800 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: assumed.

| XP an action | What |
|---|---|
| 800 | brew non vanilla |
| 400 | brew amplified |
| 300 | brew effect potion |
| 200 | brew extended |
| 150 | brew splash or lingering |
| 60 | brew base potion |

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Catalysis | 0.3 to 300 % |
| **1** | Stable Mixture | 0.1 to 100 % |
| **100** | Longer Fuse | 10 to 50 % |

**Catalysis** (level 1) - Brewing speed, from normal at level 0 to four times as fast at level 1000. Written as the percentage ADDED, so 300% is mcMMO's 4.0x.

> Never passes 300 %, whatever your level. mcMMO's own ceiling of four times brewing speed. Faster than this and the brewing stand finishes before its animation, which looks broken.

**Stable Mixture** (level 1) - How much of the normal falloff is removed from a splash potion at range. At 100% a splash potion is full strength anywhere in its radius. Nothing in vanilla does this.

> Never passes 100 %, whatever your level. Full strength at the edge of the splash is the whole effect; there is nothing beyond it.

**Longer Fuse** (level 100) - Every potion you brew lasts longer than the game would allow, by this much. Redstone already extends a potion; this is headroom above that cap, and it is applied to the bottle as it leaves the stand rather than to whoever drinks it, so a potion brewed by a master is still long when somebody else drinks it. This absorbed the five Concoctions milestones, whose own idea was ingredients the game does not accept: that would have meant rewriting what a brewing stand will take, while this reaches the same place by the same route the crafting perks use. One mechanic with five steps beats five names for one mechanic.

> Never passes 150 %, whatever your level. Effects lasting beyond about half an hour stop being potions and become permanent attributes.

---

## Swords

> Melee with a sword. Almost everything mcMMO offers here is extra damage, which is worthless against endgame gear, so this skill is rebuilt around sustain, speed of killing, and collectibles.

**Raising it.** 2,320 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: measured.

**12 experience for every point of damage you deal**, so a tough mob pays more than a
weak one without anything having to list it.

| Paid | Against |
|---|---|
| x3 | ender dragon, warden, wither |
| x1.8 | piglin brute, wither skeleton |
| x1.6 | blaze, enderman |
| x1.2 | creeper |
| x1.1 | skeleton |
| x1 | spider, zombie |
| x0.15 | chicken, cow, pig, sheep |
| x0 | iron golem, villager |

**Fades as the skill grows:** zombie is worth half at level 300; spawner spawned is worth half at level 100.

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Lifesteal | 0.01 to 15 % |
| **50** | Serrated Strikes *(active ability)* | 3 to 22 sec, 240 sec cooldown |
| **150** | Momentum | 0.6 to 4 health points |
| **200** | Sever | 5 to 25 % chance |
| **400** | Finisher | 8 to 20 % |

**Serrated Strikes** (level 50) - Every hit deals 25% of its damage to all enemies within 2.5 blocks of the target. The number of extra targets is set by the sword's material, from 1 for wood to 4 for diamond.

> Armed by: Right-click with a sword while not looking at a block to arm it, then strike. Then it lasts 3 to 22 sec and cannot be used again for 240 seconds.

**Lifesteal** (level 1) - A share of the damage you deal comes back as health.

> Never passes 50 %, whatever your level. Past this a player out-heals every source of incoming damage and simply cannot die in melee.

**Momentum** (level 150) - Bonus damage at a full streak of five unbroken hits, built up a fifth at a time. Taking any damage resets it to nothing.

**Sever** (level 200) - Chance for a mob to drop its head. The five excluded mobs already drop heads to a charged creeper, so boosting them would duplicate an existing route. Built against the More Mob Heads datapack, which covers 84 mobs: on a sword kill the mod rolls this chance itself and then asks that datapack's own table for the head, so the texture, the name, the note-block sound and the per-variant versions all come from the pack rather than being copied here. No loot table is modified. Without the datapack installed the perk quietly does nothing.

> Never passes 100 % chance, whatever your level. A chance cannot exceed certainty.

**Finisher** (level 400) - A mob below this share of its maximum health dies in one hit.

> Never passes 35 %, whatever your level. Above roughly a third of maximum health this stops being an execution and starts one-shotting healthy mobs.

---

## Axes

> Melee with an axe. mcMMO's flat damage perks are dropped; what survives is the two that feel good, plus Unarmed's Disarm rehoused here, since vanilla axes already disable shields.

**Raising it.** 2,320 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: measured.

**12 experience for every point of damage you deal**, so a tough mob pays more than a
weak one without anything having to list it.

| Paid | Against |
|---|---|
| x3 | ender dragon, warden, wither |
| x1.8 | piglin brute, wither skeleton |
| x1.6 | blaze, enderman |
| x1.2 | creeper |
| x1.1 | skeleton |
| x1 | spider, zombie |
| x0.15 | chicken, cow, pig, sheep |
| x0 | iron golem, villager |

**Fades as the skill grows:** zombie is worth half at level 300; spawner spawned is worth half at level 100.

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Critical Strikes | 0.04 to 45 % chance |
| **1** | Disarm | 0.03 to 30 % chance |
| **50** | Skull Splitter *(active ability)* | 3 to 22 sec, 240 sec cooldown |
| **250** | Greater Impact | 25 % chance |

**Skull Splitter** (level 50) - Each hit cleaves nearby enemies, plus a knockback shockwave that mcMMO does not have.

> Armed by: Right-click with an axe while not looking at a block to arm it, then strike. Then it lasts 3 to 22 sec and cannot be used again for 240 seconds.

**Critical Strikes** (level 1) - mcMMO's own number was 0% at level 0 to 37.5% at level 1000. Raised to 45% after play, because a critical is the main thing an axe does and three hits in eight read as too few. Crits feel good even when the damage itself is unnecessary, which is the whole reason this is kept on a post-scarcity server.

> Never passes 60 % chance, whatever your level. Critting more often than not stops reading as a critical hit and becomes the base damage.

**Disarm** (level 1) - Moved here from Unarmed, and retargeted at MOBS, not players: taking a bow off a skeleton or a crossbow off a pillager neutralises a ranged enemy. Vanilla axes already disable shields, so this is the axe's existing job.

> Never passes 50 % chance, whatever your level. Past this every ranged mob is permanently harmless and the fight stops existing.

**Greater Impact** (level 250) - Flat in mcMMO and flat here, which is why it carries a single rank and no ceiling: the rank is the ceiling. The launch is the fun part, and a chance that climbed with level would turn every axe blow into a punt. A quarter of axe blows against an unarmoured target hit for two points more and throw it into the air. Any armour at all cancels it, which is mcMMO's own rule and the reason it never becomes a way to keep a geared player permanently airborne.

---

## Maces

> The mace rewards falling onto things. mcMMO's flat damage and PvP perks are dropped; what is added leans into the slam, which is the weapon's actual identity.

**Raising it.** 1,960 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: measured.

**10 experience for every point of damage you deal**, so a tough mob pays more than a
weak one without anything having to list it.

| Paid | Against |
|---|---|
| x3 | ender dragon, warden, wither |
| x2 | breeze |
| x1.8 | piglin brute, wither skeleton |
| x1.6 | blaze, enderman |
| x1.2 | creeper |
| x1.1 | skeleton |
| x1 | zombie |
| x0.15 | chicken, cow, pig, sheep |
| x0 | iron golem, villager |

**Fades as the skill grows:** spawner spawned is worth half at level 100.

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Crush | 0.01 to 12 % |
| **100** | Cripple | 4 to 40 % chance |
| **300** | Ground Pound | 1.8 to 6 blocks |

**Crush** (level 1) - mcMMO uses a flat damage bonus across four ranks. Changed to a small percentage, as requested, so it stays proportionate to a weapon whose damage already scales with fall distance.

> Never passes 25 %, whatever your level. A mace slam already deals the largest hit in the game; a larger multiplier on top is not a bonus, it is a different weapon.

**Cripple** (level 100) - Chance of Slowness on hit, scaled by attack charge. mcMMO's own. Control beats damage on this server.

> Never passes 70 % chance, whatever your level. Permanent slowness on everything removes the chase from every fight.

**Ground Pound** (level 300) - The radius of the slam's shockwave. Vanilla's wind burst is fixed; this grows.

> Never passes 12 blocks, whatever your level. A larger shockwave throws every entity in a loaded area and the physics cost spikes.

---

## Archery

> Shooting a bow. The thinnest skill in the mod, because almost every idea for it already exists as an enchantment or as a crossbow. What is left is the three things vanilla genuinely cannot do.

**Raising it.** 2,720 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: measured.

**14 experience for every point of damage you deal**, so a tough mob pays more than a
weak one without anything having to list it.

| Paid | Against |
|---|---|
| x3 | ender dragon, warden, wither |
| x2 | ghast |
| x1.8 | wither skeleton |
| x1.6 | blaze, enderman, phantom |
| x1.2 | creeper |
| x1.1 | skeleton |
| x1 | zombie |
| x0.15 | chicken, cow, pig, sheep |
| x0 | iron golem, villager |

**Fades as the skill grows:** spawner spawned is worth half at level 100.

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Arrow Retrieval | 0.1 to 100 % chance |
| **50** | Spoils | 50 to 100 % chance |
| **300** | Recall | 24 to 80 % chance |

**Arrow Retrieval** (level 1) - Recover arrows from the mobs you kill. mcMMO's own, unchanged.

> Never passes 100 % chance, whatever your level. A chance cannot exceed certainty.

**Spoils** (level 50) - What an arrow kill drops arrives in the shooter's pack instead of on the ground where the mob was standing. Nothing is added and nothing is multiplied: the same drops, in a different place. Archery is the only weapon that kills at a distance, so it is the only weapon whose kills are a walk away, and this is what pays for the walk. It unlocks at 50 because archery otherwise offers a player nothing at all for its first hundred hours.

> Never passes 100 % chance, whatever your level. A chance cannot exceed certainty.

**Recall** (level 300) - A fired arrow returns to you after it lands, wherever it landed. This is NOT Infinity: it recovers the arrow rather than never spending it, and it works on tipped and spectral arrows, which Infinity refuses.

> Never passes 100 % chance, whatever your level. A chance cannot exceed certainty.

---

## Acrobatics

> Surviving falls, slipping punches and moving quietly. Copied from mcMMO almost unchanged, because mobility was never about scarcity. The only skill with no active ability.

**Raising it.** 2,400 experience a level, which is about 2.5 levels an hour when this is what
you are doing. Where that rate comes from: assumed.

| XP an action | What |
|---|---|
| 800 | dodge success per hp |
| 600 | fall damage taken per hp |
| 600 | roll success per hp |

**Pays nothing at all:** ender pearl held, inside vehicle, repeated identical fall.

**Rate limited:** dodge success per hp pays once every 20 ticks and at most 120 times a minute.

### What each level unlocks

| Level | Unlock | At that level, then at 1000 |
|---|---|---|
| **1** | Dodge | 0.05 to 50 % chance |
| **1** | Roll | 0.1 to 100 % chance |
| **100** | Silent Step | 6 to 60 % |
| **250** | Soft Boots | 10 to 40 % |
| **400** | Trailblazer | 32 to 80 % |

**Roll** (level 1) - Copied exactly from mcMMO. This is NOT fall immunity: a normal Roll negates at most 7 HP of fall damage. Sneaking while falling makes it a Graceful Roll, which doubles both the chance and the cap, to 14 HP. Anything above that still hurts, which is why no tail is needed.

> Never passes 100 % chance, whatever your level. A chance cannot exceed certainty.

**Dodge** (level 1) - Halves the incoming hit rather than avoiding it. It never procs when the halved damage would still be lethal. It also needs a second to recover between dodges, so a player surrounded by mobs cannot dodge every blow at once: being surrounded has to stay dangerous.

> Never passes 60 % chance, whatever your level. mcMMO halves damage rather than avoiding it, which is their safest design decision, and that is what makes a high chance survivable here: a dodged hit still lands for half. Half of all hits softened is a deliberate choice for this server, so the ceiling sits just above it rather than below.

**Silent Step** (level 100) - Reduces HEARING only: sculk sensors, vibrations and mobs reacting to footfalls. The Warden is excluded deliberately, so the deep dark stays frightening.

> Never passes 90 %, whatever your level. Mobs must always notice you within about four blocks, or you walk through a zombie's face untouched.

**Soft Boots** (level 250) - Reduces SIGHT only: the radius at which a mob spots you and starts pathing over. Also stops you trampling crops, which may already be a Feather Falling behaviour and needs checking in game.

> Never passes 90 %, whatever your level. Same four-block floor as Silent Step: something adjacent must always see you.

**Trailblazer** (level 400) - Movement speed on dirt path blocks, lingering a few seconds after leaving the path so junctions do not stutter. The game grants speed in whole steps of a fifth, so this lands on Speed II where it unlocks, Speed III about two thirds of the way, and Speed IV at level 1000. Speed II is the most a potion gives, so only the top rank is something vanilla cannot already do, which is the point. Gives paths a reason to exist, which no vanilla mechanic does. Not Soul Speed: different block, different world.

> Never passes 100 %, whatever your level. Past double walking speed the world cannot load chunks fast enough and the player rubber-bands.
