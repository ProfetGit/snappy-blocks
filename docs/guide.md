# Snappy Blocks guide

**Nothing blinks in or out anymore.**

Snappy Blocks makes blocks pop into place, burst into their drops, and lets the drops bounce, settle and fly into your hotbar. It is a client-side mod for **Minecraft Java 26.3, 26.2, 26.1.2, 1.21.11, 1.21.1 and 1.20.1** on **Fabric, Quilt, NeoForge and Forge**, so it works on any server, including vanilla servers and Realms.

## Features

- **Placing.** A block pops into place with a small overshoot.
- **Mining.** The block pulses, shakes or wobbles on every hit and the crack grows with it.
- **Breaking.** The block bursts or twirls away and throws chips. The drop springs out of its centre.
- **Drops.** They squash and hop when they land, with a soft step sound. Stacks slide together when they merge and shrink out when they despawn.
- **Q-throw.** Thrown items start at your hand and grow out of it.
- **Pickups.** In first person, items fly into the hotbar slot they land in. In third person they arc into your chest.
- **Denied actions.** A placement or break the server refuses regrows or shrinks back instead of snapping.

## How to use

Install it and play. Nothing to press and nothing to learn.

## Settings

Open the settings screen from the copper golem button in the Game Menu, from Mod Menu (Fabric, Quilt; Mod Menu is optional) or from the NeoForge and Forge mod list. It is the shared **Profet Mods** screen, with a live preview of every effect and Quick setup presets (Off, Calm, Default, Lively).

- A master switch, **Intensity** (50 to 150%) and **Reduced motion** (smaller movement, no hit-stop, no hop).
- **Mining animation** (Off, Pulse, Shake, Wobble) with its speed and strength.
- **Break animation** (Off, Burst, Twirl) with its speed and strength.
- **Place pop** and its speed.
- **Snappy chips:** the mod's own bouncing bits. Turn them off if another mod does block particles.
- **Placing effect** (Off, Bits, Poof, Shockwave, Explosion) with its strength. Off by default.
- **3D block particles:** block bits are small tumbling cubes. Off by default.
- **Item drops** and **Pickup flight**.

Changes show at once. The same settings live in `config/snappy_blocks.json`, where every timing is also a number you can tune.

## Compatibility

- **Client-side only.** Works on any server.
- Plays along with Sodium, Iris shaders, Continuity, Flashback re-shoots and Build Buddy.
- Sodium is supported (0.9 on 26.3 and 26.2, 0.8 on 1.21.1, 0.5 on 1.20.1); Embeddium is supported (1.21.1 NeoForge, 1.20.1 Forge). Sodium 0.8 and Iris shaders work on 1.21.11 (Fabric); Embeddium is not tested there.
- Iris shaders are supported on 26.3, 26.2, 1.21.11, 1.21.1 and 1.20.1, and Oculus on 1.20.1 Forge (tested with Complementary and BSL): growing blocks are lit like placed ones and cast their shadow. With a shader pack, glowing blocks and plants are placed without the pop.
- Other players' mining pulses show on 26.3 only.
- Mods that already animate the same thing make that one effect stand aside, so nothing is doubled: A Good Place, Stupid Block Animations, Block Motion and Fresh Block Animations (placing and mining), ItemPhysic and ItemPhysic Lite (item landing), Tiny Pickup Animation (pickup flight).

## Installation

Put the jar for your Minecraft version and loader in your `mods` folder. It does not need Fabric API. The Fabric jar also loads on Quilt; on 1.20.1 NeoForge uses the Forge jar.

To uninstall, remove the jar. Nothing is left behind in your worlds.

## Reporting bugs

The **Report bug** button in the settings screen sends a bug report from inside the game: what happened plus your Minecraft and loader versions, mod list, changed settings and recent errors. **Privacy:** reports go through Profet's report server (Cloudflare) and are posted as public issues on [GitHub](https://github.com/ProfetGit/snappy-blocks/issues). Your player name, home folder and IP addresses are removed first, and a **View report** link shows exactly what will be sent. Nothing is sent unless you press Send.

## License

All rights reserved; see [LICENSE](../LICENSE). Free to use on any server. Modpacks may include the unmodified jar with credit to Profet and a link to the official CurseForge page.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
