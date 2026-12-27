# Create: Mineral Works (Minecraft 1.21.1, NeoForge, Create 6.0.x)

> **About this project:** this is a Create mod extension. All of the code was written by AI (Claude, by Anthropic). Most of the ideas (machines, recipe chains, rules and endgame blocks) come from the project owner, Jeroteu. **It has not been tested in the game yet.** This note will change after testing.


A Create add-on with seven machines: **Rose Quartz Polisher**, **Redstone Synthesizer**, **Glowstone Infuser**, **Ore Roaster**, **Deep Press**, **Diamond Compactor** and **Bone Carver**. Jar name: `mineralworks-1.0.0.jar`.

## Crafting the machine
```
S Q S      S = Sand Paper (create:sand_paper)   Q = Nether Quartz
S H S      H = Shaft                             C = Andesite Casing
  C
```

## Using it
- Power: a shaft/cogwheel **below** the machine (like the Millstone). Costs 4 SU per RPM.
- Input: belts, funnels, hoppers, thrown items, or right-click with items.
- Output: funnels/hoppers/belts, or right-click with an empty hand.
- Speed scales with RPM (64 RPM ~ 4 units/tick).

| Input                              | Output                | Work (units) | Time @ 64 RPM |
|------------------------------------|-----------------------|--------------|---------------|
| Rose Quartz                        | Polished Rose Quartz  | 200          | ~2.5 s        |
| Nether Quartz + Redstone Dust      | Polished Rose Quartz  | 400          | ~5 s          |

## Redstone Synthesizer (second machine)
Heated, pressurised stone plus a bit of metal becomes redstone. No crops involved:

    1 Cobblestone + 1 Iron Nugget (catalyst) + 250 mB Lava  ->  4 Redstone Dust

- Optional booster: 1 **Glowstone Dust** per cycle (own slot) raises the output to **6 redstone dust**. Glowstone dust is mined or dropped by witches, nothing grows.
- Cobblestone: from a cobble generator. Lava: from a lava source (fill buckets).
- Lava goes in through **Create fluid pipes** (or any fluid handler), or as lava buckets (1000 mB each). The tank holds 4000 mB = 16 cycles. The emptied bucket can be taken back out.
- Crafting: 5 iron ingots (top row of 3 + the two sides of the middle row), 1 shaft (middle), 1 andesite casing (bottom).
- Powered from below like the polisher, 4 SU per RPM, 600 work units (~7.5 s at 64 RPM).

The full chain: cobble generator + lava + iron nuggets -> Synthesizer -> redstone dust,
then redstone dust + nether quartz -> Rose Quartz Polisher -> polished rose quartz.

## Glowstone Infuser (third machine)
Makes the Synthesizer's booster, so the whole loop is automated:

    1 Redstone Dust + 1 Gold Nugget + 125 mB Lava  ->  2 Glowstone Dust

- Lava via Create fluid pipes or lava buckets, same as the Synthesizer (4000 mB tank).
- Crafting: 5 gold ingots (top row of 3 + the two sides of the middle row), 1 shaft (middle), 1 andesite casing (bottom).
- 300 work units (~4 s at 64 RPM), 4 SU per RPM.
- Why it is worth it: one Synthesizer cycle uses 1 glowstone dust and gains 4 extra redstone, while 1 glowstone dust costs only half a redstone + half a gold nugget.

## Mineral machines (brass age and later)
No recipe uses more than 1000 mB of lava per cycle. They run only above a minimum speed, take lava through pipes (or lava buckets, 8000 mB tank), and accept items from belts, funnels, hoppers, hands and thrown items. Items can be in any slot; the machine picks the first recipe it can fully satisfy. Nothing is doubled: every product comes from a realistic chain of steps, with new intermediate items.

### Ore Roaster  (min 128 RPM, 16 SU per RPM)
Crafting: `IMI / ISI /  C ` (iron ingot, precision mechanism, shaft, brass casing).

| Inputs | Lava | Output | Time @128 RPM |
|---|---|---|---|
| 4 gravel | 250 mB | 4 tuff | 10 s |
| 4 cobblestone + 1 obsidian | 500 mB | 4 deepslate | 20 s |
| 6 tuff + 1 gunpowder | 500 mB | 3 raw copper nuggets | 30 s |
| 6 deepslate + 1 gunpowder + 1 bone char | 750 mB | 2 raw zinc nuggets | 45 s |
| 2 bone char + 2 bone meal | 500 mB | 2 gunpowder | 40 s |
| 4 sand + 2 bone char | 500 mB | 4 soul sand | 20 s |

Raw nuggets are smelted (furnace or blast furnace) into Create's copper / zinc nuggets, then crafted into ingots as usual.

### Deep Press  (min 256 RPM, 32 SU per RPM)
Crafting: `BMB /  D  / SC ` (brass ingot, precision mechanism, diamond, shaft, andesite casing).

| Inputs | Lava | Output | Time @256 RPM |
|---|---|---|---|
| 2 bone char + 1 iron nugget | 1000 mB | 1 diamond scrap | 60 s |
| 1 obsidian + 4 glowstone dust | 1000 mB | 1 crying obsidian | 40 s |
| 2 crying obsidian + 4 soul sand | 1000 mB | **5% chance** of 1 netherite scrap nugget; 25% chance that 1 crying obsidian or 2 soul sand come back | 180 s |

9 netherite scrap nuggets craft into 1 netherite scrap (and back). Netherite ingots use the normal recipe.

### Diamond Compactor  (min 128 RPM, 16 SU per RPM)
Crafting: `BMB /  P  / SC ` (brass ingot, precision mechanism, piston, shaft, andesite casing).

| Inputs | Lava | Output | Time @128 RPM |
|---|---|---|---|
| 8 diamond scrap | 500 mB | 1 diamond | 20 s |

### Bone Carver  (min 64 RPM, 8 SU per RPM, no lava)
Crafting: `IWI /  C ` (2 iron ingots, Create mechanical saw, andesite casing).

| Inputs | Output | Time @64 RPM |
|---|---|---|
| 1 bone block | 2 synthetic bones | 10 s |

## Endgame: Yield Chamber and Resonance Amplifier
Both need a Diamond Compactor and a Deep Press to craft, and both depend on several separate production lines.

New items and where they come from:

| Item | Made in | Inputs |
|---|---|---|
| Heat Catalyst | Deep Press (90 s at 256 RPM, 1000 mB lava) | 1 netherite scrap nugget + 4 diamond scrap + 2 bone char |
| Coolant (x2) | crafting table | 4 synthetic bone + 4 bone char + 1 water bucket |
| Resonance Crystal | Diamond Compactor (80 s at 128 RPM, 500 mB lava) | 16 diamond scrap + 2 netherite scrap nuggets |
| Mineral Flux (x2) | Ore Roaster (60 s at 128 RPM, 750 mB lava) | 4 raw copper nuggets + 4 raw zinc nuggets + 1 gunpowder |

### Yield Chamber (min 128 RPM, 128 SU per RPM = 16384 SU)
Crafting: `PBP / CSD /  B ` (precision mechanism, brass casing, Diamond Compactor, shaft, Deep Press).
Place it **touching** a machine (any side). Each time that machine finishes a job, the output is **doubled**, using up
one charge of Heat Catalyst (1 catalyst = 24 boosted jobs), one charge of Coolant (1 = 12 boosted jobs) and 250 mB lava.
If anything is missing the machine just works normally and nothing is used up. It never boosts the netherite recipe,
or the recipes for Heat Catalyst, Resonance Crystal and Mineral Flux (`"boostable": false` in their recipe files).
Feed it by hand, belts, funnels or pipes like the other machines (8000 mB tank). Goggles show the charges left.

### Resonance Amplifier (network multiplier)
Crafting: `BPB / CND / BSB` (brass casing, precision mechanism, Diamond Compactor, netherite ingot, Deep Press, shaft).
It makes **no power of its own**. Connect it to a kinetic network with a shaft at its **bottom**, like a machine. While it
is supplied it multiplies the stress capacity that the network's real generators already provide: with 8 **Amplifier
Coils** (crafting: `SES / EDE / SES`: brass sheet, electron tube, diamond; anywhere in the 3x3x3 cube around it) the
multiplier is **x2**, with fewer coils it is between x1 and x2. Example: a network that makes 200,000 SU gets 400,000 SU.
If the generators stop, or the amplifier runs out of upkeep, the bonus disappears at once (and an overloaded network
stops, like in Create). With no generator on the network it does nothing.

The block itself costs 256 SU per RPM. Only one amplifier per network works at a time; extra ones idle and use no upkeep.
Upkeep, used only while it is actually amplifying: base cost is 1 Resonance Crystal per 20 minutes, 1 Mineral Flux per
2 minutes and 20 mB lava per second (16000 mB tank). **The upkeep scales with the bonus**: it burns (1 + bonus / 100,000)
times faster, rounded down. Example: a 50,000 SU network (+50,000) = x1, 200,000 SU (+200,000) = x3 (a crystal lasts about
6.7 minutes, 60 mB lava per second), 400,000 SU = x5. Goggles show the bonus, the coils, the upkeep left and the burn rate.

How it works inside Create: a network's capacity is the sum of its sources, and a block that is not a source cannot add
to it. So the amplifier is an ordinary network member with **negative stress** (its base cost minus the bonus). Create adds
up the stress of all members, so this lowers the total exactly like extra capacity would. The bonus is recalculated every
tick from the capacities Create reports for the real sources.

## Ponder (animated guides)
Hold **W** while looking at a Mineral Works machine, or while hovering over one of its items in the inventory or in JEI,
to open its Ponder scene, just like Create's own blocks. There is one scene per machine (Polisher, Synthesizer,
Infuser, Ore Roaster, Deep Press, Diamond Compactor, Bone Carver, Yield Chamber, Resonance Amplifier). The items point
to the scene of the machine that makes or uses them (Amplifier Coil, Resonance Crystal and Mineral Flux go to the
amplifier, Heat Catalyst and Coolant to the Yield Chamber, and so on). The scenes show the machine spinning on its
shaft, items being fed in, and the numbers (RPM, stress, lava, upkeep) as text. They are explanations, not a
recording of the real recipe running. The text is in `lang/en_us.json` under `mineralworks.ponder.*`.

## Recipes are data files
The Roaster, Deep Press, Compactor and Carver read their recipes from JSON files
(`data/mineralworks/recipe/machine/*.json`, type `mineralworks:machine`). Edit them, or add your own in a datapack or
modpack, without touching any Java. Fields: `machine`, `inputs` (item + count), `lava`, `work`, `output`, `count`,
and optionally `bonus_chance`, `bonus_count`, `refunds`, `refund_chance`. Work units per tick = RPM / 16.
Recipe viewers: the four data-driven machines (Ore Roaster, Deep Press, Diamond Compactor, Bone Carver) have native plugins for **JEI**, **EMI** and **REI**, so their recipes, lava, time and chances show in whichever one is installed. None of them is required. The Polisher, Synthesizer and Infuser use fixed recipes and are explained in Ponder and the guide book instead. All three plugins compile, but none has been tried in the game yet.

## Goggles and feedback
Look at a machine with Engineer's Goggles to see its status (working, too slow, needs lava, output full, waiting for
items), the minimum RPM, stress, and the lava level. A machine that is spun too slowly puffs smoke. Each finished
job plays a sound, and every item has a tooltip saying where it comes from.

## Good to know about Create's own recipes
Create already crushes **tuff** with crushing wheels: 10% chance each of a copper nugget and a zinc nugget (plus other
nuggets). Since the Ore Roaster makes tuff from gravel, that is a slow, lava-hungry second route to copper and zinc
that skips gunpowder and bone char. It costs about 10 tuff per nugget, against 2 tuff per copper nugget in the Roaster,
so it stays the worse route. If you want it gone, remove it with a datapack.

Bone char also burns as fuel (like charcoal, 800 ticks) and crafts into black dye.

## Bone chain (no mobs needed)
- Bone meal (from a skeleton farm, or composter-free sources) -> 9 bone meal craft a bone block -> **Bone Carver** -> 2 synthetic bones.
- Synthetic bone -> 1 bone meal (crafting table) or 1 bone char (heated mixer).
- Real bone (skeleton farm) -> 2 bone char (heated mixer: basin over a blaze burner).
- So synthetic bone is a lossy but mob-free route: less bone meal and less bone char than a real bone.

## Animations and sounds
- All machines: spinning wheel, a rising glowing lava surface, the current item turning on the wheel, working sounds that rise in pitch with RPM.
- Deep Press: the piston slams down, with smoke and an anvil thud.
- Diamond Compactor: diamond scraps spiral inward under the piston, flash, and fuse into a diamond.
- Bone Carver: a bone block spins and shrinks, then two bones pop out.
All of this is untested visually, since I could not run Minecraft here. Tell me if anything looks off.

## Build
Needs JDK 21 and internet access to maven.createmod.net, maven.neoforged.net and maven.ithundxr.dev.
```
gradle build        # jar ends up in build/libs/
gradle runClient    # test in a dev environment
```
If `create_version` in gradle.properties does not resolve, set it to an exact published
Create 1.21.1 version (see https://maven.createmod.net/com/simibubi/create/create-1.21.1/).

## Balance cheat sheet (numbers to tune)
Time per cycle at 128 and 256 RPM (work / (RPM/16) ticks) and output per hour at 256 RPM, one machine, no Yield Chamber. Change `work`, `lava` or counts in the recipe JSON to tune; upkeep constants are at the top of `ResonanceAmplifierBlockEntity.java`.

| recipe | machine | lava | 128 RPM | 256 RPM | out/hour @256 |
|---|---|---|---|---|---|
| bone_block_to_synthetic_bone | bone_carver | 0 mB | 5 s | 2 s | 2880.0 |
| bone_char_to_diamond_scrap | deep_press | 1000 mB | 120 s | 60 s | 60.0 |
| bone_char_to_gunpowder | ore_roaster | 500 mB | 40 s | 20 s | 360.0 |
| cobblestone_to_deepslate | ore_roaster | 500 mB | 20 s | 10 s | 1440.0 |
| crying_obsidian_to_netherite_scrap_nugget | deep_press | 1000 mB | 360 s | 180 s | 1.0 |
| deepslate_to_raw_zinc_nuggets | ore_roaster | 750 mB | 45 s | 22 s | 320.0 |
| diamond_scrap_to_diamond | diamond_compactor | 500 mB | 20 s | 10 s | 360.0 |
| gravel_to_tuff | ore_roaster | 250 mB | 10 s | 5 s | 2880.0 |
| heat_catalyst | deep_press | 1000 mB | 180 s | 90 s | 40.0 |
| mineral_flux | ore_roaster | 750 mB | 60 s | 30 s | 240.0 |
| obsidian_to_crying_obsidian | deep_press | 1000 mB | 80 s | 40 s | 90.0 |
| resonance_crystal | diamond_compactor | 500 mB | 80 s | 40 s | 90.0 |
| sand_to_soul_sand | ore_roaster | 500 mB | 20 s | 10 s | 1440.0 |
| tuff_to_raw_copper_nuggets | ore_roaster | 500 mB | 30 s | 15 s | 720.0 |

These are estimates; I could not play-test them here, so expect to adjust after your first session.

## Where every ingredient comes from
Run `python3 tools/audit_progression.py`. It lists each machine-recipe input and the machine or crafting recipe that makes it (or 'base game'), and fails if something has no source. Current result: 0 problems.

## New in this version
- Mob-free gunpowder (Ore Roaster: 2 bone char + 2 bone meal), soul sand (Roaster: 4 sand + 2 bone char) and crying obsidian (Deep Press: 1 obsidian + 4 glowstone dust). Soul sand and crying obsidian are not boosted by the Yield Chamber.
- A Mineral Works advancement tree (16 steps, from the Polisher to the Amplifier).
- Machine item tooltips mention the goggles; each machine has its own particles while working.

## In-game guidebook (optional)
If the Patchouli mod is installed, craft a **Mineral Works Guide** with 1 book + 1 polished rose quartz (shapeless). It covers power, lava, goggles, every machine and the endgame. You also receive the book automatically with your first Mineral Works advancement (the root "Mineral Works" one, which triggers right after you join a world) and the recipe is unlocked in the recipe book. Without Patchouli nothing happens: the recipe and book files are ignored. The Ponder scenes (hold W on an item) remain the main tutorial.

## Production Planner (like Satisfactory's calculators)
Craft it with a book, an electron tube and a brass sheet, then right-click. Search an item, enter how many per minute you want, and it shows the machines needed and the raw items per minute (plus lava). Buttons: RPM (64/128/256/512) and `#` (try another recipe for the target).
- Covers Mineral Works machines (exact times), furnace and blast furnace recipes, hand crafting (instant) and every Create-style processing recipe, including add-ons that build on Create's recipe class. Create machine times are estimates because they depend on speed.
- Items in the item tag `mineralworks:planner_raw` count as raw materials; a datapack can add more.
- Not covered: fluids other than lava, Yield Chamber boosts, mod machines that use their own recipe classes.
