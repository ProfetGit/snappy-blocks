# Changelog

## 0.0.96 — 2026-12-18

- Fixed: blocks with connected textures (Fusion, Continuity) could switch to their lone, unconnected picture while being placed, mined or broken. The animation now keeps the same picture as the block it stands in for.

## 0.0.95 — 2026-12-15

- Fixed: a block from another mod that is drawn by special code instead of a normal model (for example the AntOS computer) broke as a plain textured cube. It now breaks the way it does without Snappy Blocks. Vanilla blocks such as chests and lecterns keep the break animation.

## 0.0.94 — 2026-12-14

- Minecraft 1.21.1 and 1.20.1: the placing dust is now drawn from the same view as the placed block. This should fix dust showing up away from the block when another mod shifts the view.
- Nothing changes for Minecraft 26.4 in this version.

## 0.0.93 — 2026-12-14

- Snappy Blocks now runs on Forge for Minecraft 26.4.
- With Sable physics on Minecraft 1.21.1, placing, mining and breaking blocks on moving builds are now animated.
- Fixed on Minecraft 1.21.1: with Sodium 0.6 installed, placed blocks appeared at once without the placing animation.

## 0.0.90 — 2026-12-10

- Fixed on Minecraft 1.20.1: with Sodium Dynamic Lights, Indium and Continuity (connected textures) installed together, blocks being placed or mined could turn dark by the light of a torch in your hand.

## 0.0.89 — 2026-12-09

- Snappy Blocks now runs on Minecraft 26.4 (Fabric, Quilt and NeoForge). Forge for 26.4 follows when the loader is out.
- Nothing changes for Minecraft 1.21.1 and 1.20.1 in this version.

## 0.0.88 — 2026-12-05

- With Timber's chop mode, a log you are chopping no longer flashes back to full width while you hit it. On Minecraft 26.2, and on 26.3 Fabric, Quilt and Forge, the mining animation now moves the narrowed log itself. On other versions (and 26.3 NeoForge) chopped logs keep the normal mining look. Chopped logs also no longer get the break-apart burst.
- Fixed on Minecraft 1.20.1 to 1.21.11: the cracks on a block being mined stayed behind while the block shook or bulged. They now move with it.
- Fixed block crumbs that end up inside a block turning black in places lit by a light another mod adds, such as a lantern carried on the belt.

## 0.0.82 — 2026-12-03

- Flowers, grass and other plants now play the placing animation with a shader pack on too (not yet on Minecraft 1.21.11 and 26.1.2, where they still just appear).
- Plants you place by hand that can be built over, such as short grass, ferns, tall grass and dead bushes, now play the placing animation like flowers do.
- Fixed see-through plants and other cut-out blocks from other mods flashing solid squares while placed, mined or broken on Forge 1.21.11.
- Blocks on Sable's moving structures are now left without animation.
- On Forge 1.20.1 and 1.21.1 (and NeoForge 1.20.1) the title screen no longer asks you to report a crash. 0.0.79 missed these.

## 0.0.79 — 2026-12-03

- Two new placing animations: Twirl (the block spins into place) and Drop (it falls and wobbles like jelly). Pick one under the placing animation setting, and see each in the settings preview.
- Dropped items now land like slime: they stretch while falling and squash when they hit the ground. The old small hop is still there under Item landing.
- Fixed seeing through the world: with Sodium, mining with the Shake animation (or placing and breaking next to a chunk edge) could leave a see-through gap beside the block.
- Fixed dark and black patches round a block while it is still on its way into place, including with Sodium or Embeddium and smooth lighting off.
- Fixed block particles turning black when you place a block over them.
- The title screen no longer asks you to report a crash. The Report bug button in the settings stays.
- On Fabric 26.x, a bursting or twirling block keeps the exact colour and light of the block that stood there, also with shaders.

## 0.0.69

- The game's own block crumbs (from breaking, mining, running and falling) now shrink away instead of blinking out, flat or as 3D cubes.

## 0.0.68 — 2026-12-01

- Break chips no longer hang from ceilings and spin there when you mine under a roof. ([#43](https://github.com/ProfetGit/snappy-blocks/issues/43))
- The shockwave and poof clouds no longer turn black, for example with Particle Core or when placing blocks quickly. Snappy Blocks now draws them itself instead of handing them to the game's particle system. ([#46](https://github.com/ProfetGit/snappy-blocks/issues/46))
- With a shader pack on, glass, stained glass, panes, leaves and ice now animate like other blocks. Glowing blocks and plants still appear without the animation.

## 0.0.65 — 2026-11-30

- Fixed a crash with ItemPhysic as soon as an item lay on the ground. ([#29](https://github.com/ProfetGit/snappy-blocks/issues/29))
- The shockwave's ring now follows the placing strength: much smaller at low strength, a little wider above 100%. ([#30](https://github.com/ProfetGit/snappy-blocks/issues/30))
- Blocks placed into grass or snow layers now pop up from the ground and get their placing effect on the ground, instead of from the side you clicked. ([#30](https://github.com/ProfetGit/snappy-blocks/issues/30))

## 0.0.64 — 2026-11-28

More fixes from your in-game reports.

- Fixed blocks turning black while they pop in or move with Continuity connected textures (Minecraft 1.20.1 and 1.21.1). ([#18](https://github.com/ProfetGit/snappy-blocks/issues/18))
- Fixed the crack overlay disappearing behind a moving block with Flerovium. ([#17](https://github.com/ProfetGit/snappy-blocks/issues/17))
- Fixed 3D block particles staying flat with Flerovium, and with Sodium on Minecraft 1.21.1.
- Shader packs are now noticed with older Oculus versions, so animated blocks are lit like the real ones under them.
- The crash report prompt no longer blames Snappy Blocks for another mod's crash on Forge just because the report lists Snappy Blocks among the game's code changes.
- A saved bug report about another mod's crash is no longer kept.

## 0.0.63 — 2026-11-28

Bug fixes from your in-game reports. Thank you for sending them!

- Fixed a crash when the settings screen opened on the title screen (Minecraft 26.x), for example from the crash report prompt. ([#7](https://github.com/ProfetGit/snappy-blocks/issues/7), [#8](https://github.com/ProfetGit/snappy-blocks/issues/8), [#11](https://github.com/ProfetGit/snappy-blocks/issues/11), [#13](https://github.com/ProfetGit/snappy-blocks/issues/13))
- Fixed a crash with mods that tick entities on several threads at once. ([#9](https://github.com/ProfetGit/snappy-blocks/issues/9))
- Fixed a see-through flash around a newly placed block with Sodium and More Culling. ([#12](https://github.com/ProfetGit/snappy-blocks/issues/12))
- The crash report prompt no longer blames Snappy Blocks for crashes caused by other mods on Forge and NeoForge. ([#14](https://github.com/ProfetGit/snappy-blocks/issues/14), [#15](https://github.com/ProfetGit/snappy-blocks/issues/15), [#16](https://github.com/ProfetGit/snappy-blocks/issues/16))

## 0.0.62 — 2026-11-27

Every animation now has its own speed, so blocks can move as slowly and smoothly as you like. All three default to 100%, the look you already have.

- **New: Mining animation speed** (25-150%). Below 100% the block makes one slow, unbroken movement for as long as you mine and settles when you stop, instead of jolting on every hit. Above 100% the jolt is quicker.
- **New: Break animation speed** (50-150%). Lower, the burst or twirl takes longer and looks smoother; the first beat stays quick and the drop still shows before you can pick it up.
- **New: Place animation speed** (40-150%): how fast a placed block grows into place.
- A block placed where one is still breaking now hides the old animation.
- The settings screen uses Minecraft's own title and button lettering.

## 0.0.61 — 2026-11-27

- **New: Mining animation** setting: **Off**, **Pulse** (the bulge so far, still the default), **Shake** (the whole block twists and tips with every hit, harder as it gives way) or **Wobble** (it stretches one way and then the other, like jelly). It replaces the Mining pulse switch; your old on/off choice is kept.
- **New: Mining strength** slider (25-200%): how far the block moves with every hit and how hard the bits fly.
- **New: Break animation** setting: **Off**, **Burst** (the one so far, still the default) or **Twirl** (the block winds up, spins faster and faster with a little hop, flings its bits off and collapses into its drop). It replaces the Break burst switch; your old on/off choice is kept.
- **New: Break strength** slider (25-200%): how far the block moves, how many bits fly and how far.
- **The new settings screen is on every version now** (26.3, 26.2, 26.1.2, 1.21.11, 1.21.1, 1.20.1; Fabric, Quilt, NeoForge and Forge): live previews of every effect, Quick setup, Report bug and Ko-fi buttons. The copper golem button in the Game Menu now shows on NeoForge and Forge too.
- **Tidier mod list** on the left of the settings screen: smaller rows with room for the full mod name, and the scrollbar sits flush.

## 0.0.53 — 2026-11-26

- **New settings screen on Minecraft 26.3**: Snappy Blocks has live previews of every effect in the shared Profet Mods screen (also opened by the copper golem button in the Game Menu on Fabric and Quilt), together with the other Profet mods you have installed. Cancel puts every option back.
- **New: Report bug** button in the settings screen (Minecraft 26.3): write what happened and send it from inside the game. It attaches your Minecraft, loader, mod list, changed settings and recent errors (your name, home folder and IPs hidden) and posts it as a public GitHub issue. If sending fails, the report is copied and GitHub opens instead.
- Bug reports have short fields for what happened, the steps and what you expected; a **View report** link shows exactly what gets sent; your draft is kept until it is sent. After a crash caused by a Profet mod, the title screen offers to report it with the crash attached. New **Ko-fi** button in the settings footer.
- **Better block chips** (every version): chips spin as they fly, bounce off the ground (glass skitters, wool hops softly, sand and leaves stay where they land), turn flat as they settle and shrink away. A break throws a mix of big chunks, medium chips and small bits, out of the side you mined. Mining hits throw more, and harder, as the block gives way.
- **New: Effect strength** slider (25-200%) for the placing effect.
- **New: Placing effect** (off by default), played where you place a block: **Bits** of it puff out round its foot, a dust **Poof** or **Shockwave** (new cloud art, tinted like the block), or an **Explosion** of its pieces in every direction.
- **New: 3D block particles** (off by default): block bits are small tumbling cubes, the mod's chips and vanilla's own breaking, mining, running and landing crumbs. Smoke, flames and other particles stay as they are.
- The break chip count moved to the `burst.bits` number in the config file (default 12; the old `burst.chips` entry is no longer read).
- **New: Snappy chips switch** (every version). Turn off the chunky bits of the block that fly off when mining and breaking, for example when another mod such as Physics Mod does block particles. The pulse, the burst and the drops stay.

## 0.0.31 — 2026-11-23

- **Fix: ores under shader packs** (Minecraft 26.3 with Iris and Sodium, e.g. Complementary). Mining an ore now makes it bulge like any other block, and the ore keeps its glow and its colour while it pulses. Before, the bulging copy lost the pack's gem glow and flickered darker on every hit.

## 0.0.30 — 2026-11-15

- **Fix: the crack texture flickered while mining** (every version: 26.3, 26.2, 1.21.11, 1.21.1 and 1.20.1, all loaders). On every hit the bulging block hid the crack for a moment; the crack now stays on the block through the whole pulse.

## 0.0.29 — 2026-11-15

- **New: in-game settings.** A settings button in Mod Menu (Fabric, Quilt) and in the NeoForge and Forge mod lists: turn Snappy Blocks off, turn on Reduced motion, switch each effect on or off (place pop, mining pulse, break burst, item drops, pickup flight) and set the intensity from 50 to 150%. Changes show at once. Mod Menu is optional.

## 0.0.28 — 2026-11-14

- **Fix: colour and shadow popping in after a block is placed** (1.21.11 with Sodium and Iris shaders, smooth lighting on). The growing block now has the same ambient occlusion as the finished block, so nothing changes shade when the placement ends (Fabric and NeoForge).

## 0.0.27 — 2026-11-13

- **Fix: crash when joining a world on Minecraft 1.21.11 with Sodium** (Fabric and Quilt). The world could not be entered at all. Snappy Blocks now works with Sodium 0.8 and Iris 1.10 shaders on 1.21.11, including the growing block's shadow.
- A hook into another mod that does not match its version now switches off quietly instead of crashing the game.

## 0.0.26 — 2026-11-12

- **New: Minecraft 1.21.11** on Fabric, Quilt, NeoForge and Forge. Same effects as the other versions: place pop, mining pulse, break burst and item effects. Sodium, Iris and Embeddium are not supported on 1.21.11 yet.

## 0.0.25 — 2026-11-05

- **Embeddium:** blocks now pop into place with Embeddium too (1.21.1 NeoForge and 1.20.1 Forge), and a broken block no longer blinks out before its break animation on 1.21.1.
- **Oculus shaders (1.20.1 Forge):** Snappy Blocks now notices an Oculus shader pack, so growing blocks are lit like placed ones (no lighting pop at the end) and cast their shadow, as with Iris.
- **Fix: modded plants and other cutout blocks** (Forge and NeoForge, 1.21.1 and 1.20.1) no longer show solid planes behind their leaves for a moment when they break, place or pulse. Their model sets the cutout layer itself, and the animation now reads it from there.

## 0.0.24 — 2026-11-04

- **New: Minecraft 26.2** on Fabric, Quilt, NeoForge and Forge. On 26.2 the mining pulse follows your own hits only (the game sends no hit events for other players), and the place pop hands off to the new block when its chunk mesh is rebuilt. Works with Sodium 0.9 and Iris 1.11 on 26.2, including the growing block's shadow under shaders.

## 0.0.23 — 2026-11-04

- **Fix: works with Get It Together, Drops!** (and any server that merges dropped items over a wider area). Items that merge into a stack farther away now slide into it instead of shrinking away.

## 0.0.22 — 2026-11-04

- **New: Minecraft 26.3 on NeoForge and Forge.** Same effects as the Fabric build: place pop, mining pulse, break burst and item effects.

## 0.0.21 — 2026-11-04

Everything since 0.0.15, for all versions:

- **New: Minecraft 1.20.1** on Fabric, Quilt, Forge and NeoForge (NeoForge 47.1 loads the Forge jar).
- **New: the 26.3 build is updated** with every fix below (CurseForge had 0.0.13 for 26.3).
- **Sodium:** blocks now pop into place and pulse under the pickaxe with Sodium installed (Sodium 0.8 on 1.21.1, Sodium 0.5 on 1.20.1). Embeddium and Rubidium: only the place pop stands aside.
- **Shaders (Iris):** no more lighting pop when a block finishes placing, and growing blocks cast their shadow while they grow (26.3, 1.21.1, 1.20.1; tested with Complementary and BSL). The mining pulse no longer flashes the shaded side of a block.
- Fixed: with Sodium or Embeddium, a broken block blinked out for a moment before its break animation.
- Fixed: picked-up items flew off to the side while walking or sprinting (1.21.1).
- Fixed (Forge): the crack overlay now grows with the mining pulse.
- `pulse.shaded` in the `tune` section of `config/snappy_blocks.json` (default 1) turns the pulse bulge off under shaders if you prefer. An older config may still have it at 0 from 0.0.18: set it to 1 for the bulge.

## 0.0.20 — 2026-11-04

- Fixed (1.21.1 with Iris shaders): the lighting no longer pops when a block finishes placing. Shader packs that ask for ambient occlusion in the vertex alpha (Complementary, BSL) got the real block with its soft corner shading, but the growing copy without it, so the sides and bottom looked lighter until the block landed. The copy now carries the same shading. The same applies to the mining pulse and the break burst.

## 0.0.19 — 2026-11-04

- Fixed (1.21.1 with Iris shaders): a block growing in now casts its shadow while it grows. Before, the shadow popped in only once the block had finished placing, because Iris draws its shadow map from the chunk mesh and never saw the growing copy.
- Fixed (shader packs): the mining pulse made the shaded side of a block flash lighter on every hit, because shaders lit the pulsing copy brighter than the real block. Block copies (pulse, place pop, break burst) are now drawn through Iris's terrain shader, the one the chunk mesh uses, so the flash is gone and the bulge stays. `pulse.shaded` in the `tune` section of `config/snappy_blocks.json` (default 1) turns the bulge off under shaders if you prefer.

## 0.0.17 — 2026-11-04

- Added (1.21.1 with Sodium 0.8): blocks now pop into place and pulse under the pickaxe with Sodium installed. Before, Sodium switched both off on 1.21.1. Sodium builds the mod has no hook for (older 1.21.1 Sodium) still switch only the place pop off; the mining pulse, break burst and item effects stay on.
- Embeddium and Rubidium: only the place pop stands aside now; the mining pulse stays.

## 0.0.16 — 2026-11-04

- Fixed (1.21.1 with Sodium or Embeddium): a broken block blinked out for about a tenth of a second and then reappeared to play its break animation. Sodium never told the mod when its new mesh was ready, so the animation waited out a fixed timer; it now follows Sodium's own mesh upload.
- Fixed (1.21.1): while walking or sprinting, picked-up items did not fly into their hotbar slot but swung off to the side and under the screen. The flight now moves with you, and its end follows the walking bob, so it lands on the slot.

## 0.0.15 — 2026-11-03

- Fixed: on NeoForge and Forge 1.21.1 the game crashed at launch next to Sodium ("Modules sodium and snappy_blocks export package net.caffeinemc.mods.sodium.client.render.chunk"). The jar carried Sodium placeholder classes it only needs while compiling; they are gone from every jar now.

## 0.0.14 — 2026-11-03

Snappy Blocks now runs on **Minecraft 1.21.1** too, on Fabric, Quilt, NeoForge and Forge. The Fabric 26.3 build is not part of this release.

- Same place pop, mining pulse, break burst, item landing, Q-throw, merge, despawn and pickup flight as on 26.3.
- Chests and banners pop and burst like other blocks.
- Not on 1.21.1: other players' mining pulses (the server doesn't send their hits there), and a burst for blocks a piston destroys (vanilla sends no event for them).
- Sodium and Iris are not supported on 1.21.1 yet: with Sodium installed, the place pop and the mining pulse stand aside.

## 0.0.13 — 2026-11-02

First public build. Blocks, drops and pickups move instead of blinking in and out. Client-side only: it works on any server.

- **Placing** a block pops it into place with a small overshoot.
- **Mining** pulses the block on every hit; the crack overlay grows with it.
- **Breaking** punches the block, shrinks it away and throws material chips. The drop springs out of the block's centre.
- **Drops** squash and hop when they land, with a soft step sound. Merging stacks slide together, and despawning items shrink out.
- **Q-throw** starts at your hand and grows out of it.
- **Pickups** arc into your chest, or fly into your hotbar slot in first person.
- **Denied** placements and breaks (spawn protection, world border) regrow or shrink back instead of snapping.
- **Config** in `config/snappy_blocks.json`: a switch per effect, intensity from 50 to 150, and **Calm** for reduced motion (smaller movement, no hit-stop, no hop). Every timing is a number in the file and changes while the game runs.
- Plays along with Sodium, Iris shaders, Continuity, Flashback re-shoots and Build Buddy. Mods that already animate the same thing (A Good Place, ItemPhysic Lite, Tiny Pickup Animation, Block Motion) make that effect stand aside.
