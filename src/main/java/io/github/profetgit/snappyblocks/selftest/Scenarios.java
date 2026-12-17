package io.github.profetgit.snappyblocks.selftest;

import io.github.profetgit.snappyblocks.Compat;
import io.github.profetgit.snappyblocks.Clock;
import io.github.profetgit.snappyblocks.Probe;
import io.github.profetgit.snappyblocks.Tune;
import io.github.profetgit.snappyblocks.SnappyBlocks;
import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.burst.Break;
import io.github.profetgit.snappyblocks.burst.Bursts;
import io.github.profetgit.snappyblocks.pop.Hidden;
import io.github.profetgit.snappyblocks.burst.Chip;
import io.github.profetgit.snappyblocks.burst.Looks;
import io.github.profetgit.snappyblocks.item.Ghosts;
import io.github.profetgit.snappyblocks.item.ItemFx;
import io.github.profetgit.snappyblocks.pop.Pops;
import io.github.profetgit.snappyblocks.pop.ShaderPack;
import io.github.profetgit.snappyblocks.pulse.Pulses;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The test scenes. M0: the hooks see predicted placements, breaks, level events 2001/2020, and remote changes. */
final class Scenarios {
    static final int Y = 100;
    /** Where mp role "a" places a block that role "b" must see appear. */
    static final BlockPos MP_SPOT = new BlockPos(2, Y, 0);

    private Scenarios() {}

    static void cmd(MinecraftServer s, String c) {
        s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), c);
    }

    static void say(Minecraft mc, String command) {
        mc.player.connection.sendCommand(command);
    }

    static Script build() {
        Script s = new Script();
        s.run(mc -> TestCompat.createWorld(mc, "sbtest-" + System.currentTimeMillis()))
            .until("world to load", 2400, mc -> mc.player != null && mc.level != null && mc.gui.screen() == null)
            .waitTicks(40)
            .check("world loaded", mc -> mc.player.isAlive() ? null : "player not alive");
        s.server(srv -> {
            cmd(srv, "gamerule random_tick_speed 0");
            cmd(srv, "gamerule advance_time false");
            cmd(srv, "time set " + System.getProperty("snappy_blocks.selftest.time", "6000"));
            cmd(srv, "forceload add -16 -16 16 16");
        }).until("platform chunks", 1200, mc -> {
            ServerLevel l = mc.getSingleplayerServer().overworld();
            for (int[] c : new int[][] {{-14, -14}, {14, 14}, {0, 0}}) if (!l.hasChunkAt(new BlockPos(c[0], Y, c[1]))) return false;
            return true;
        }).server(srv -> platform(srv)).waitTicks(40);
        String only = System.getProperty("snappy_blocks.selftest.scenes", "all");
        List<String> names = new ArrayList<>(List.of("smoke", "pop", "burst", "breaks", "pulse", "mining", "drops", "deny", "events", "bepop", "landing", "merge", "despawn", "farm1000", "pickup", "pickupwalk", "plants", "particles"));
        names.addAll(ScaleScenes.NAMES);
        // the settings screen scene needs a 1920x1080 window: only when named
        if (Arrays.asList(only.split(",")).contains("ui")) names.add("ui");
        // needs a connected-texture addon and pack (ct-forge): only when named
        if (Arrays.asList(only.split(",")).contains("ctlook")) names.add("ctlook");
        // a film set for old-against-new clips of the break animation: only when named
        if (Arrays.asList(only.split(",")).contains("twirlclip")) names.add("twirlclip");
        // film sets for the placing animations and the item landings: only when named
        if (Arrays.asList(only.split(",")).contains("placeclip")) names.add("placeclip");
        if (Arrays.asList(only.split(",")).contains("slimeclip")) names.add("slimeclip");
        // one placement at a time in sun, in a gap, under a roof and on a block, for looking at the light: only when named
        if (Arrays.asList(only.split(",")).contains("placelight")) names.add("placelight");
        // a block placed over the chips of one just broken there, which lie inside the new block: only when named
        if (Arrays.asList(only.split(",")).contains("chiplight")) names.add("chiplight");
        for (String r : ReportScenes.NAMES) if (Arrays.asList(only.split(",")).contains(r)) names.add(r);
        // a shaking block on a chunk-section edge, seen from the side: only when named (look at the frames)
        if (Arrays.asList(only.split(",")).contains("shakeedge")) names.add("shakeedge");
        // a held torch in a dark room (addon sdl, GitHub issue 66): only when named
        if (Arrays.asList(only.split(",")).contains("dynlight")) names.add("dynlight");
        // GitHub issue 74: a block in a connected-texture wall mined with each style, then broken: only when named
        if (Arrays.asList(only.split(",")).contains("ctmbreak")) names.add("ctmbreak");
        for (String name : names) {
            if (!only.equals("all") && !Arrays.asList(only.split(",")).contains(name)) continue;
            switch (name) {
                case "smoke" -> smoke(s);
                case "pop" -> pop(s);
                case "burst" -> burst(s);
                case "breaks" -> breaks(s);
                case "mining" -> mining(s);
                case "pulse" -> pulse(s);
                case "drops" -> drops(s);
                case "deny" -> deny(s);
                case "events" -> events(s);
                case "bepop" -> bepop(s);
                case "landing" -> landing(s);
                case "merge" -> merge(s);
                case "despawn" -> despawn(s);
                case "farm1000" -> farm(s);
                case "pickup" -> pickup(s);
                case "pickupwalk" -> pickupWalk(s);
                case "plants" -> plants(s);
                case "particles" -> ParticleScenes.add(s);
                case "ui" -> UiScenes.add(s);
                case "ctlook" -> ctLook(s);
                case "twirlclip" -> twirlClip(s);
                case "placeclip" -> placeClip(s);
                case "slimeclip" -> slimeClip(s);
                case "placelight" -> placeLight(s);
                case "chiplight" -> chipLight(s);
                case "shakeedge" -> shakeEdge(s);
                case "dynlight" -> dynLight(s);
                case "ctmbreak" -> ctmBreak(s);
                default -> {
                    if (ReportScenes.NAMES.contains(name)) ReportScenes.add(s, name);
                    else ScaleScenes.add(s, name);
                }
            }
        }
        return s;
    }

    /**
     * GitHub issue 18: blocks a connected-texture mod retextures (stone: full method; dirt between deepslate: overlay),
     * drawn by our copies while they pulse and pop. Frames go to out/frames/ctlook-*, to be looked at.
     */
    private static void ctLook(Script s) {
        for (String[] round : new String[][] {{"stone", "stone"}, {"overlay", "dirt"}}) {
            String name = "ctlook-" + round[0], block = round[1];
            BlockPos at = new BlockPos(0, Y, 0);
            s.server(srv -> {
                clearArea(srv);
                String side = block.equals("stone") ? "stone" : "deepslate";
                cmd(srv, "setblock -1 " + Y + " 0 minecraft:" + side);
                cmd(srv, "setblock 1 " + Y + " 0 minecraft:" + side);
                cmd(srv, "setblock 0 " + Y + " 0 minecraft:" + block);
                cmd(srv, "tp @p 1.2 " + Y + " -1.8 24 28");
                cmd(srv, "gamemode survival @p");
                cmd(srv, "clear @p");
                cmd(srv, "item replace entity @p weapon.mainhand with minecraft:" + block + " 8");
            }).waitTicks(30).run(mc -> {
                if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                aim(mc, at);
            }).waitTicks(4).run(mc -> SelfTest.startCapture(name, 150));
            for (int i = 0; i < 4; i++) s.run(mc -> Pulses.hit(at, net.minecraft.core.Direction.NORTH)).waitTicks(6);
            s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false))).waitTicks(30).check(name, mc -> {
                    SelfTest.stopCapture();
                    if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                    return mc.level.getBlockState(at.above()).isAir() ? "nothing was placed" : null;
                });
        }
        s.server(srv -> platform(srv));
    }

    /**
     * GitHub issue 74: the middle block of a 5 x 3 wall of a connected-texture block (addon ct-fabric) is mined with each
     * style and then broken; its copy must keep the look the standing block has. Frames in out/frames/ctmbreak-*.
     */
    private static void ctmBreak(Script s) {
        BlockPos at = new BlockPos(0, Y + 1, 0);
        for (String style : new String[] {"pulse", "shake", "wobble"}) {
            String name = "ctmbreak-" + style;
            s.server(srv -> {
                clearArea(srv);
                cmd(srv, "fill -2 " + Y + " 0 2 " + (Y + 2) + " 0 minecraft:stone");
                cmd(srv, "tp @p 0.5 " + Y + " -2.6 0 14");
                cmd(srv, "gamemode survival @p");
                cmd(srv, "clear @p");
            }).waitTicks(30).run(mc -> {
                Config.get().pulseStyle = style;
                if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                SelfTest.startCapture(name, 120);
            }).waitTicks(4);
            for (int i = 0; i < 5; i++) s.run(mc -> Pulses.hit(at, net.minecraft.core.Direction.SOUTH)).waitTicks(5);
            s.server(srv -> cmd(srv, "setblock 0 " + (Y + 1) + " 0 minecraft:air destroy")).waitTicks(40).check(name, mc -> {
                SelfTest.stopCapture();
                if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                Config.get().pulseStyle = "pulse";
                return null;
            });
        }
        s.server(srv -> platform(srv));
    }

    private static void platform(MinecraftServer srv) {
        cmd(srv, "fill -12 " + (Y - 1) + " -12 12 " + (Y - 1) + " 12 minecraft:stone");
        cmd(srv, "fill -12 " + Y + " -12 12 " + (Y + 6) + " 12 minecraft:air");
        cmd(srv, "tp @p 0.5 " + Y + " -2.5 0 30");
        cmd(srv, "gamemode survival @p");
        cmd(srv, "clear @p");
    }

    /** Predicted placement, a survival break with its 2020 hits and 2001, and the clock running. */
    private static void smoke(Script s) {
        BlockPos under = new BlockPos(0, Y - 1, 0), placeAt = under.above();
        // stone by hand: ~150 ticks of mining, so the server sends many 2019/2020 hits
        BlockPos dirt = new BlockPos(1, Y, 0);
        long[] clock = new long[1];
        s.server(srv -> {
            cmd(srv, "item replace entity @p weapon.mainhand with minecraft:stone 8");
            cmd(srv, "setblock 1 " + Y + " 0 minecraft:stone");
        }).waitTicks(10).run(mc -> {
            Probe.placed = Probe.placedPredicted = 0;
            clock[0] = Clock.ticks();
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(under).add(0, 0.5, 0), Direction.UP, under, false));
        }).waitTicks(10).check("place_predicted", mc -> {
            if (!mc.level.getBlockState(placeAt).is(Blocks.STONE)) return "no stone at " + placeAt + ": " + mc.level.getBlockState(placeAt);
            if (Probe.placedPredicted < 1 || !placeAt.equals(Probe.lastPlaced)) return "probe: " + Probe.summary() + " last " + Probe.lastPlaced;
            return null;
        }).check("clock_runs", mc -> Clock.ticks() > clock[0] ? null : "clock stuck at " + Clock.ticks());

        int[] t = {0};
        // the slot change goes to the server before mining starts; the button is held through vanilla's continueAttack
        s.run(mc -> TestCompat.selectSlot(mc.player, 8)).waitTicks(4).run(mc -> {
            Probe.removed = Probe.removedPredicted = Probe.destroyEvents = Probe.hitEvents = 0;
            aim(mc, dirt);
            SelfTest.attack = true;
        }).until("stone to break", 400, mc -> {
            aim(mc, dirt);
            if (mc.level.getBlockState(dirt).isAir()) {
                SelfTest.attack = false;
                return true;
            }
            t[0]++;
            return false;
        }).waitTicks(10).check("break_predicted", mc -> Probe.removedPredicted >= 1 && dirt.equals(Probe.lastRemoved) ? null
            : "probe: " + Probe.summary() + " last " + Probe.lastRemoved)
            .check("event_2001", mc -> Probe.destroyEvents >= 1 && dirt.equals(Probe.lastDestroyEvent) ? null : "probe: " + Probe.summary())
            .check("event_2020", mc -> hits(dirt, t[0]))
            .run(mc -> SnappyBlocks.LOG.info("[selftest] smoke probe: {}, mined {} ticks", Probe.summary(), t[0]));

        // GitHub issue 29: drawing a dropped item, also under a mod that takes item drawing over (addon itemphysic)
        int[] posed = new int[1];
        s.run(mc -> posed[0] = Probe.itemPoses).server(srv -> cmd(srv, item(0.5, Y + 0.5, -0.5, "apple", 1, ",PickupDelay:200")))
            .waitTicks(30).check("item_drawn", mc -> Compat.landAside || Probe.itemPoses > posed[0] ? null : "the item pose hook never ran")
            .server(srv -> cmd(srv, "kill @e[type=item]"));
    }

//? if >=26.3 {
    private static String hits(BlockPos dirt, int ticks) {
        return Probe.hitEvents >= 10 && dirt.equals(Probe.lastHitEvent) ? null : "probe: " + Probe.summary() + " after " + ticks + " mining ticks";
    }
//?} else {
/*    // no level event 2020 before 1.21.2 and on 26.2: the player's own hit starts a pulse every four ticks
    private static String hits(BlockPos dirt, int ticks) {
        return Pulses.started >= 10 ? null : "pulses started " + Pulses.started + " after " + ticks + " mining ticks";
    }
*///?}

    static void aim(Minecraft mc, BlockPos at) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 c = Vec3.atCenterOf(at);
        double dx = c.x - eye.x, dy = c.y - eye.y, dz = c.z - eye.z;
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    record Place(BlockPos against, Direction face, String item) {
        BlockPos at() {
            return against.relative(face);
        }
    }

    /** The blocks the pop scene places (var `items`: ids joined by +). */
    static final String[] ITEMS = items(System.getProperty("snappy_blocks.selftest.items", ""));

    private static String[] items(String named) {
        return (named.isEmpty() ? "stone+oak_planks+glass+dirt+cobblestone+oak_log+bricks+oak_leaves+glowstone+white_wool" : named).split("[+]");
    }

    /** One round: a 5x3 floor layer, a layer on top, a side column on the east, torches on the west wall. */
    static List<Place> round(int seed) {
        List<Place> out = new ArrayList<>();
        int i = seed;
        for (int layer = 0; layer < 2; layer++) {
            for (int z = -1; z <= 1; z++) {
                for (int x = -2; x <= 2; x++) {
                    out.add(new Place(new BlockPos(x, Y - 1 + layer, z), Direction.UP, ITEMS[i++ % ITEMS.length]));
                }
            }
        }
        for (int y = 0; y < 2; y++) {
            for (int z = -1; z <= 1; z++) out.add(new Place(new BlockPos(2, Y + y, z), Direction.EAST, ITEMS[i++ % ITEMS.length]));
        }
        for (int z = -1; z <= 1; z++) out.add(new Place(new BlockPos(-2, Y + 1, z), Direction.WEST, "torch"));
        return out;
    }

    /**
     * PRD §13 M1: every placement pops, is hidden from the mesh while it grows, and hands back to the chunk mesh with no
     * watchdog. Frames of the first placements go to out/frames/pop for `wb img flicker` and a contact sheet.
     */
    private static void pop(Script s) {
        int rounds = Integer.getInteger("snappy_blocks.selftest.rounds", 2);
        int gap = Integer.getInteger("snappy_blocks.selftest.gap", 8);
        int[] base = new int[4];
        long[] ns = new long[1];
        int[] frames0 = new int[1];
        for (int r = 0; r < rounds; r++) {
            int round = r;
            List<Place> places = round(r * 3);
            s.server(srv -> {
                cmd(srv, "fill -4 " + Y + " -2 4 " + (Y + 3) + " 2 minecraft:air");
                cmd(srv, "tp @p 0.5 " + Y + " -3.5 0 42");
                cmd(srv, "gamemode creative @p");
                cmd(srv, "gamerule send_command_feedback false");
            }).waitTicks(20).run(mc -> {
                base[0] = Pops.started;
                base[1] = Pops.handedOff;
                base[2] = Pops.watchdogs;
                ns[0] = Pops.spentNanos;
                frames0[0] = SelfTest.frames;
                if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                mc.gui.hud.getChat().clearMessages(false);
                if (round == 0) SelfTest.startCapture("pop", Integer.getInteger("snappy_blocks.selftest.capture", 12 * gap * 3 + 30));
            });
            for (Place p : places) {
                s.server(srv -> cmd(srv, "item replace entity @p weapon.mainhand with minecraft:" + p.item() + " 64"))
                    .waitTicks(1)
                    .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(p.against()).relative(p.face(), 0.5), p.face(), p.against(), false)))
                    .waitTicks(gap - 1);
            }
            s.waitTicks(30).run(mc -> {
                SelfTest.stopCapture();
                if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            }).check("pop_round" + r, mc -> {
                int started = Pops.started - base[0], handed = Pops.handedOff - base[1], dogs = Pops.watchdogs - base[2];
                int missing = 0, expected = 0;
                for (Place p : places) {
                    if (mc.level.getBlockState(p.at()).isAir()) missing++;
                    else if (Pops.eligible(mc.level.getBlockState(p.at()))) expected++;
                }
                double ms = (Pops.spentNanos - ns[0]) / 1e6 / Math.max(1, SelfTest.frames - frames0[0]);
                SnappyBlocks.LOG.info("[selftest] pop round {}: {} placed, {} eligible, {} popped, {} handed off, {} watchdog, {} missing, {} ms/frame",
                    round, places.size(), expected, started, handed, dogs, missing, String.format("%.4f", ms));
                if (missing > 0) return missing + " of " + places.size() + " blocks not placed";
                if (started != expected) return "popped " + started + " of " + expected + " eligible";
                if (handed != started || dogs > 0) return "handed off " + handed + " of " + started + ", " + dogs + " watchdog";
                if (Pops.active() > 0 || !Hidden.isEmpty()) return Pops.active() + " pops left, hidden set not empty";
                if (ms > 0.25) return String.format("%.3f ms/frame > 0.25", ms);
                if (round == 0 && Boolean.getBoolean("snappy_blocks.selftest.shadows") && Pops.shadowDrawn == 0) return "no pop copy was drawn into the shadow pass";
                return null;
            });
        }
        popSpeeds(s);
    }

    /**
     * PRD §13 M1 break core: server-side breaks (2001 then the block update, as another player's break arrives) and a
     * predicted survival break each burst; every drop that spawns at a burst's centre is claimed, hidden, then revealed
     * by the burst (not by the watchdog). Frames go to out/frames/burst.
     */
    /**
     * Cutout plants burst with their transparency (frames: no solid planes behind the leaves). Var `plants` takes block
     * ids joined by + (a comma fans mt.py out into one job per value), e.g. modded ones (Forge/NeoForge give those their layer in the model, not in ItemBlockRenderTypes).
     */
    private static void plants(Script s) {
        String[] plants = System.getProperty("snappy_blocks.plants", "minecraft:short_grass,minecraft:poppy,minecraft:fern,minecraft:dandelion").split("[+,]");
        int[] base = new int[1];
        s.server(srv -> {
            cmd(srv, "fill -4 " + (Y - 1) + " -2 4 " + (Y - 1) + " 2 minecraft:grass_block");
            cmd(srv, "fill -4 " + Y + " -2 4 " + (Y + 3) + " 2 minecraft:air");
            cmd(srv, "kill @e[type=item]");
            cmd(srv, "tp @p 0.5 " + Y + " -2.5 0 35");
            cmd(srv, "gamemode survival @p");
            for (int i = 0; i < plants.length; i++) cmd(srv, "setblock " + (i - plants.length / 2) + " " + Y + " 0 " + plants[i]);
        }).waitTicks(20).run(mc -> {
            base[0] = Bursts.started;
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            SelfTest.startCapture("plants", 40 + plants.length * 12);
        });
        for (int i = 0; i < plants.length; i++) {
            int x = i - plants.length / 2;
            s.server(srv -> cmd(srv, "setblock " + x + " " + Y + " 0 minecraft:air destroy")).waitTicks(12);
        }
        s.waitTicks(20).check("plants_burst", mc -> {
            int started = Bursts.started - base[0];
            SnappyBlocks.LOG.info("[selftest] plants: {} bursts for {} plants {}", started, plants.length, Arrays.toString(plants));
            return started == plants.length ? null : "bursts " + started + " of " + plants.length;
        });
    }

    // Shake on a block in a two-deep wall whose west neighbour lies in the next chunk section (x = 0), seen from the
    // east: the slit the twist opens must show the neighbour's side, never the sky through it. Frames in out/frames/shakeedge.
    private static void shakeEdge(Script s) {
        BlockPos at = new BlockPos(0, Y + 1, 0);
        int[] base = new int[1];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "fill -4 " + Y + " 0 3 " + (Y + 3) + " 1 minecraft:dirt");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
            cmd(srv, "tp @p 2.0 " + Y + " -1.8 48 3");
        }).waitTicks(60).run(mc -> {
            Config.get().pulseStyle = "shake";
            Config.get().chips = false;
            base[0] = Pulses.hid;
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            SelfTest.startCapture("shakeedge", 100);
        }).waitTicks(4);
        for (int i = 0; i < 6; i++) s.run(mc -> Pulses.hit(at, net.minecraft.core.Direction.NORTH)).waitTicks(4);
        s.waitTicks(20).check("shakeedge", mc -> {
            SelfTest.stopCapture();
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            Config.get().pulseStyle = "pulse";
            Config.get().chips = true;
            return Pulses.hid > base[0] && io.github.profetgit.snappyblocks.pop.Hidden.isEmpty() ? null : "the block was not hidden and put back";
        }).server(srv -> platform(srv));
    }

    // GitHub issue 66: a torch in the off hand, a block mined with the bare hand in a sealed dark room, lit by a
    // dynamic-lights mod (addon sdl). Three spots: on the floor, flush in a wall, in the floor. Var notorch=true is the
    // control. Frames in out/frames/dynlight-*.
    private static void dynLight(Script s) {
        String block = System.getProperty("snappy_blocks.selftest.block", "minecraft:stone");
        BlockPos[] spots = {new BlockPos(0, Y, 0), new BlockPos(0, Y + 1, 0), new BlockPos(0, Y - 1, 0)};
        String[] names = {"free", "wall", "ground"};
        for (int i = 0; i < spots.length; i++) {
            BlockPos at = spots[i];
            String name = "dynlight-" + names[i];
            int spot = i;
            s.server(srv -> {
                clearArea(srv);
                cmd(srv, "time set 18000");
                cmd(srv, "gamerule send_command_feedback false");
                cmd(srv, "fill -6 " + (Y - 1) + " -6 6 " + (Y - 1) + " 4 minecraft:stone");
                cmd(srv, "fill -6 " + (Y + 3) + " -6 6 " + (Y + 3) + " 4 minecraft:stone");
                cmd(srv, "fill -6 " + Y + " -6 -6 " + (Y + 2) + " 4 minecraft:stone");
                cmd(srv, "fill 6 " + Y + " -6 6 " + (Y + 2) + " 4 minecraft:stone");
                cmd(srv, "fill -6 " + Y + " -6 6 " + (Y + 2) + " -6 minecraft:stone");
                cmd(srv, "fill -6 " + Y + " 4 6 " + (Y + 2) + " 4 minecraft:stone");
                if (spot == 1) cmd(srv, "fill -5 " + Y + " 0 5 " + (Y + 2) + " 0 minecraft:stone");
                cmd(srv, "setblock " + at.getX() + " " + at.getY() + " " + at.getZ() + " " + block);
                cmd(srv, "gamemode survival @p");
                cmd(srv, "clear @p");
                if (!Boolean.getBoolean("snappy_blocks.selftest.notorch")) cmd(srv, "item replace entity @p weapon.offhand with minecraft:torch");
                cmd(srv, "tp @p 0.5 " + Y + " " + (spot == 2 ? "-0.6" : "-1.4") + " 0 30");
            }).waitTicks(100).run(mc -> {
                TestCompat.selectSlot(mc.player, 0);
                Config.get().pulseStyle = System.getProperty("snappy_blocks.selftest.style", "pulse");
                SnappyBlocks.LOG.info("[selftest] dynlight styles: pulse {} break {}", Config.get().pulseStyle, Config.get().breakStyle);
                mc.gui.hud.getChat().clearMessages(false);
                aim(mc, at);
            }).waitTicks(20).run(mc -> SelfTest.startCapture(name, 900)).waitTicks(6);
            mine(s, at, 300);
            s.waitTicks(20).check(name, mc -> {
                SelfTest.stopCapture();
                Config.get().pulseStyle = "pulse";
                return mc.level.getBlockState(at).isAir() ? null : "not mined";
            });
            if (spot == 0) {
                // the place pop: the block goes back where it was, the torch still in the off hand
                s.server(srv -> cmd(srv, "item replace entity @p weapon.mainhand with " + block + " 8")).waitTicks(40)
                    .run(mc -> SelfTest.startCapture("dynlight-pop", 90)).waitTicks(6)
                    .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(at.below()).add(0, 0.5, 0), Direction.UP, at.below(), false)))
                    .waitTicks(40).check("dynlight-pop", mc -> {
                        SelfTest.stopCapture();
                        return mc.level.getBlockState(at).isAir() ? "nothing was placed" : null;
                    });
            }
            s.server(srv -> platform(srv));
        }
    }

    // Twirl on three blocks in front of one still camera (a pumpkin on the grass, a bookshelf and an ore set in a
    // shaded wall), at real speed and at a quarter of it. The capture frame each one flings its chips on goes to
    // <name>.chips.txt, so two runs (var look=false: the mod's own copy) can be laid side by side.
    // every placing animation on the same spots: two blocks on the floor, a door, one on top and one squeezed between
    private static void placeClip(Script s) {
        List<Place> places = List.of(new Place(new BlockPos(2, Y - 1, 1), Direction.UP, "bookshelf"),
            new Place(new BlockPos(0, Y - 1, 1), Direction.UP, "hay_block"),
            new Place(new BlockPos(-2, Y - 1, 1), Direction.UP, "oak_door"),
            new Place(new BlockPos(0, Y, 1), Direction.UP, "pumpkin"),
            new Place(new BlockPos(2, Y, 1), Direction.WEST, "bricks"));
        int[] base = new int[4];
        for (int rate : new int[] {20, 5}) {
            for (int style = 0; style < io.github.profetgit.snappyblocks.pop.Place.STYLES.length; style++) {
                int n = style;
                String id = io.github.profetgit.snappyblocks.pop.Place.STYLES[style], name = "place-" + id + "-" + rate;
                s.server(srv -> {
                    cmd(srv, "gamerule send_command_feedback false");
                    cmd(srv, "gamemode creative @p");
                    cmd(srv, "fill -14 " + (Y - 1) + " -12 14 " + (Y - 1) + " 10 minecraft:grass_block");
                    cmd(srv, "fill -14 " + Y + " -12 14 " + (Y + 6) + " 10 minecraft:air");
                    cmd(srv, "fill -5 " + Y + " 3 5 " + (Y + 2) + " 3 minecraft:stone_bricks");
                    cmd(srv, "kill @e[type=item]");
                    cmd(srv, "tp @p 0.5 " + Y + " -2.9 0 22");
                }).waitTicks(60).run(mc -> {
                    Config.get().popStyle = id;
                    mc.options.fov().set(55);
                    if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                    mc.gui.hud.getChat().clearMessages(false);
                    base[0] = Pops.started;
                    base[1] = Pops.handedOff;
                    base[2] = Pops.watchdogs;
                    base[3] = Pops.styled[n];
                }).server(srv -> cmd(srv, "tick rate " + rate)).waitTicks(5).run(mc -> SelfTest.startCapture(name, 2000)).waitTicks(4);
                for (Place p : places) {
                    s.server(srv -> cmd(srv, "item replace entity @p weapon.mainhand with minecraft:" + p.item() + " 64"))
                        .waitTicks(2)
                        .run(mc -> {
                            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                                new BlockHitResult(Vec3.atCenterOf(p.against()).relative(p.face(), 0.5), p.face(), p.against(), false));
                            SnappyBlocks.LOG.info("[selftest] {}: {} at {} -> {}", name, p.item(), p.at(), Pops.styleAt(p.at()));
                        })
                        .waitTicks(13);
                }
                s.waitTicks(20).check(name, mc -> {
                    SelfTest.stopCapture();
                    int started = Pops.started - base[0], handed = Pops.handedOff - base[1], dogs = Pops.watchdogs - base[2];
                    int styled = Pops.styled[n] - base[3];
                    SnappyBlocks.LOG.info("[selftest] {}: {} popped, {} in style, {} handed off, {} watchdog", name, started, styled, handed, dogs);
                    // both halves of the door count; the squeezed block may fall back to the pop
                    // five placements, the door is two blocks
                    if (started != places.size() + 1) return started + " pops of " + (places.size() + 1) + " blocks";
                    if (styled < places.size() - 1) return styled + " in " + id;
                    return handed == started && dogs == 0 ? null : handed + " of " + started + " handed off, " + dogs + " watchdog";
                }).server(srv -> cmd(srv, "tick rate 20")).waitTicks(10);
            }
        }
        s.run(mc -> {
            Config.get().popStyle = "pop";
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        }).server(srv -> platform(srv));
    }

    // The light on a placement, one capture per spot and style, slowed: open ground in the sun, a one-block gap, a spot
    // under a roof and on top of a block. The same blocks in the same order every run, so frames compare across builds.
    private static void placeLight(Script s) {
        String[] spots = {"sun", "gap", "roof", "top"};
        List<Place> places = List.of(new Place(new BlockPos(3, Y - 1, 1), Direction.UP, "oak_planks"),
            new Place(new BlockPos(1, Y - 1, 1), Direction.UP, "bricks"),
            new Place(new BlockPos(-3, Y - 1, 1), Direction.UP, "oak_planks"),
            new Place(new BlockPos(-1, Y, 1), Direction.UP, "oak_planks"));
        String named = System.getProperty("snappy_blocks.selftest.styles", "");
        String[] styles = (named.isEmpty() ? "pop+twirl+drop" : named).split("[+]");
        for (String id : styles) {
            for (int spot = 0; spot < spots.length; spot++) {
                Place p = places.get(spot);
                String name = "light-" + id + "-" + spots[spot];
                int[] base = new int[2];
                s.server(srv -> {
                    cmd(srv, "gamerule send_command_feedback false");
                    cmd(srv, "gamemode creative @p");
                    cmd(srv, "time set 6000");
                    cmd(srv, "fill -14 " + (Y - 1) + " -12 14 " + (Y - 1) + " 10 minecraft:grass_block");
                    cmd(srv, "fill -14 " + Y + " -12 14 " + (Y + 6) + " 10 minecraft:air");
                    cmd(srv, "setblock 2 " + Y + " 1 minecraft:stone");
                    cmd(srv, "setblock 0 " + Y + " 1 minecraft:stone");
                    cmd(srv, "setblock -1 " + Y + " 1 minecraft:stone");
                    cmd(srv, "fill -4 " + (Y + 3) + " 0 -2 " + (Y + 3) + " 3 minecraft:spruce_planks");
                    cmd(srv, "fill -4 " + Y + " 3 -2 " + (Y + 2) + " 3 minecraft:spruce_planks");
                    cmd(srv, "kill @e[type=item]");
                    cmd(srv, "tp @p 0.5 " + Y + " -2.9 0 24");
                    cmd(srv, "item replace entity @p weapon.mainhand with minecraft:" + p.item() + " 64");
                }).waitTicks(80).run(mc -> {
                    Config.get().popStyle = id;
                    mc.options.fov().set(60);
                    // smooth lighting off: the flat lighting path reads one cell per side
                    mc.options.ambientOcclusion().set(!Boolean.getBoolean("snappy_blocks.selftest.flat"));
                    if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                    mc.gui.hud.getChat().clearMessages(false);
                    base[0] = Pops.started;
                    base[1] = Pops.handedOff;
                }).server(srv -> cmd(srv, "tick rate 5")).waitTicks(4).run(mc -> SelfTest.startCapture(name, 600)).waitTicks(3)
                    .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(p.against()).relative(p.face(), 0.5), p.face(), p.against(), false)))
                    .waitTicks(20).check(name, mc -> {
                        SelfTest.stopCapture();
                        int started = Pops.started - base[0], handed = Pops.handedOff - base[1];
                        return started == 1 && handed == 1 ? null : started + " popped, " + handed + " handed off";
                    }).server(srv -> cmd(srv, "tick rate 20")).waitTicks(5);
            }
        }
        s.run(mc -> {
            Config.get().popStyle = "pop";
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        }).server(srv -> platform(srv));
    }

    // lays white block particles on a floor, then places a dark block over them
    private static void chipLight(Script s) {
        BlockPos at = new BlockPos(0, Y, 1);
        for (String id : new String[] {"pop", "drop"}) {
            String name = "chips-" + id;
            int[] base = new int[1];
            s.server(srv -> {
                cmd(srv, "gamerule send_command_feedback false");
                cmd(srv, "gamerule block_drops false");
                cmd(srv, "gamemode creative @p");
                cmd(srv, "time set 6000");
                cmd(srv, "fill -14 " + (Y - 1) + " -12 14 " + (Y - 1) + " 10 minecraft:smooth_stone");
                cmd(srv, "fill -14 " + Y + " -12 14 " + (Y + 6) + " 10 minecraft:air");
                cmd(srv, "kill @e[type=item]");
                cmd(srv, "tp @p 0.5 " + Y + " -1.2 0 27");
                cmd(srv, "item replace entity @p weapon.mainhand with minecraft:deepslate_bricks 64");
            }).waitTicks(80).run(mc -> {
                Config.get().popStyle = id;
                mc.options.fov().set(55);
                if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                mc.gui.hud.getChat().clearMessages(false);
            }).server(srv -> cmd(srv, "tick rate 5")).waitTicks(4)
                .run(mc -> {
                    var crumb = new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK,
                        net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState());
                    // a patch a little wider than the spot, as the chips of a block just broken beside it lie
                    for (int i = 0; i < 14; i++) {
                        for (int k = 0; k < 14; k++) mc.level.addParticle(crumb, at.getX() - 0.15 + i * 0.1, at.getY() + 0.1, at.getZ() - 0.15 + k * 0.1, 0, 0, 0);
                    }
                }).waitTicks(3).run(mc -> {
                    base[0] = Probe.relit;
                    SelfTest.startCapture(name, 600);
                }).waitTicks(2)
                .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at.below()).relative(Direction.UP, 0.5), Direction.UP, at.below(), false)))
                .waitTicks(14).check(name, mc -> {
                    SelfTest.stopCapture();
                    int lit = Probe.relit - base[0];
                    return !mc.level.getBlockState(at).isAir() && lit > 0 ? null : "block " + mc.level.getBlockState(at) + ", " + lit + " particles relit";
                }).server(srv -> cmd(srv, "tick rate 20")).waitTicks(5);
        }
        s.run(mc -> {
            Config.get().popStyle = "pop";
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        }).server(srv -> {
            cmd(srv, "gamerule block_drops true");
            platform(srv);
        });
    }

    // single stacks dropped from a height, with the hop and with the slime landing
    private static void slimeClip(Script s) {
        String[] items = {"apple", "slime_ball", "diamond", "bread"};
        int[] base = new int[1];
        for (int rate : new int[] {20, 5}) {
            for (String id : io.github.profetgit.snappyblocks.item.ItemFx.LANDINGS) {
                String name = "land-" + id + "-" + rate;
                s.server(srv -> {
                    cmd(srv, "gamerule send_command_feedback false");
                    cmd(srv, "gamemode spectator @p");
                    cmd(srv, "fill -14 " + (Y - 1) + " -12 14 " + (Y - 1) + " 10 minecraft:smooth_stone");
                    cmd(srv, "fill -14 " + Y + " -12 14 " + (Y + 6) + " 10 minecraft:air");
                    cmd(srv, "fill -5 " + Y + " 3 5 " + (Y + 2) + " 3 minecraft:stone_bricks");
                    cmd(srv, "kill @e[type=item]");
                    cmd(srv, "tp @p 0.5 " + Y + " -0.9 0 34");
                }).waitTicks(60).run(mc -> {
                    Config.get().landingStyle = id;
                    mc.options.fov().set(50);
                    if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                    mc.gui.hud.getChat().clearMessages(false);
                    base[0] = ItemFx.landings;
                }).server(srv -> cmd(srv, "tick rate " + rate)).waitTicks(5).run(mc -> SelfTest.startCapture(name, 2000)).waitTicks(4);
                for (int i = 0; i < items.length; i++) {
                    double x = 1.55 - 0.7 * i;
                    String stack = items[i];
                    s.server(srv -> cmd(srv, item(x, Y + 2.6, 1.2, stack, 1, ",Motion:[0.0,0.0,0.0]"))).waitTicks(4);
                }
                s.waitTicks(36).check(name, mc -> {
                    SelfTest.stopCapture();
                    int landed = ItemFx.landings - base[0];
                    SnappyBlocks.LOG.info("[selftest] {}: {} landings", name, landed);
                    return landed == items.length ? null : landed + " landings of " + items.length;
                }).server(srv -> cmd(srv, "tick rate 20")).waitTicks(10);
            }
        }
        s.run(mc -> {
            Config.get().landingStyle = "slime";
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        }).server(srv -> {
            cmd(srv, "kill @e[type=item]");
            platform(srv);
        });
    }

    private static void twirlClip(Script s) {
        String[] targets = {"2 " + Y + " 0", "0 " + (Y + 1) + " 1", "-2 " + (Y + 1) + " 1"};
        String[] blocks = {"pumpkin", "bookshelf", "deepslate_redstone_ore"};
        String[] rest = {"air", "air", "air"};
        int[] base = new int[3];
        for (int rate : new int[] {20, 5}) {
            String name = "twirl-" + rate;
            s.server(srv -> {
                cmd(srv, "gamerule send_command_feedback false");
                cmd(srv, "gamemode spectator @p");
                cmd(srv, "fill -14 " + (Y - 1) + " -12 14 " + (Y - 1) + " 8 minecraft:grass_block");
                cmd(srv, "fill -14 " + Y + " -12 14 " + (Y + 6) + " 8 minecraft:air");
                cmd(srv, "fill -4 " + Y + " 1 4 " + (Y + 2) + " 2 minecraft:stone_bricks");
                cmd(srv, "fill -4 " + (Y + 3) + " 0 4 " + (Y + 3) + " 2 minecraft:spruce_planks");
                for (int i = 0; i < targets.length; i++) cmd(srv, "setblock " + targets[i] + " minecraft:" + blocks[i]);
                cmd(srv, "kill @e[type=item]");
                cmd(srv, "kill @e[type=experience_orb]");
                cmd(srv, "tp @p 0.5 " + Y + " -3.4 0 9");
            }).waitTicks(100).run(mc -> {
                Config.get().breakStyle = "twirl";
                mc.options.fov().set(50);
                if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                base[0] = Bursts.started;
                base[1] = Looks.drawn;
            }).server(srv -> cmd(srv, "tick rate " + rate)).waitTicks(5).run(mc -> SelfTest.startCapture(name, 2000)).waitTicks(8);
            for (int i = 0; i < targets.length; i++) {
                String at = targets[i], left = rest[i];
                s.server(srv -> cmd(srv, "setblock " + at + " minecraft:" + left + " destroy")).waitTicks(18);
            }
            s.check(name, mc -> {
                SelfTest.stopCapture();
                int started = Bursts.started - base[0], looks = Looks.drawn - base[1];
                SnappyBlocks.LOG.info("[selftest] {}: {} bursts, {} library draws", name, started, looks);
                boolean library = !"false".equals(System.getProperty("snappy_blocks.blocklook"));
                if (started != targets.length) return "bursts " + started + " of " + targets.length;
                return library == looks > 0 ? null : looks + " library draws with the library " + (library ? "on" : "off");
            }).server(srv -> cmd(srv, "tick rate 20")).waitTicks(10);
        }
        s.run(mc -> {
            Config.get().breakStyle = "burst";
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        }).server(srv -> platform(srv));
    }

    // every break animation on a free-standing block and on one set in a wall (its hidden sides come into view): the
    // drops are claimed and shown by the animation, never by the watchdog
    private static void breaks(Script s) {
        int[] base = new int[3];
        String[] was = new String[1];
        s.server(srv -> {
            cmd(srv, "fill -4 " + Y + " -2 4 " + (Y + 3) + " 2 minecraft:air");
            cmd(srv, "kill @e[type=item]");
            cmd(srv, "tp @p 1.5 " + Y + " -1.7 28 27");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "gamerule send_command_feedback false");
        }).waitTicks(20).run(mc -> {
            was[0] = Config.get().breakStyle;
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        });
        for (String style : Break.STYLES) {
            for (String kind : new String[] {"open", "wall", "strong"}) {
                boolean wall = kind.equals("wall");
                int strength = kind.equals("strong") ? 200 : 100;
                String name = "breaks-" + style + "-" + kind;
                s.server(srv -> {
                    cmd(srv, "fill -2 " + Y + " 0 2 " + (Y + 2) + " 1 minecraft:" + (wall ? "stone" : "air"));
                    cmd(srv, "setblock 0 " + Y + " 0 minecraft:bookshelf");
                    cmd(srv, "kill @e[type=item]");
                }).waitTicks(15).run(mc -> {
                    Config.get().breakStyle = style;
                    Config.get().breakStrength = strength;
                    base[0] = Bursts.started;
                    base[1] = Bursts.claimed;
                    base[2] = Bursts.watchdogs;
                    SelfTest.startCapture(name, 60);
                }).waitTicks(3).server(srv -> cmd(srv, "setblock 0 " + Y + " 0 minecraft:air destroy")).waitTicks(40).check(name, mc -> {
                    SelfTest.stopCapture();
                    int started = Bursts.started - base[0], claimed = Bursts.claimed - base[1], dogs = Bursts.watchdogs - base[2];
                    if (started != 1) return "bursts " + started + " of 1";
                    if (claimed < 1 || dogs > 0) return "claimed " + claimed + ", " + dogs + " by watchdog";
                    if (Bursts.hiddenDrops() > 0) return Bursts.hiddenDrops() + " drops still hidden";
                    return null;
                });
            }
        }
        breakSpeeds(s);
        s.run(mc -> {
            Config.get().breakStyle = was[0];
            Config.get().breakStrength = 100;
            Config.get().breakSpeed = 100;
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        }).server(srv -> platform(srv));
    }

    // every break animation slowed and sped up: the drops show (by themselves, and by tick 8 when slowed) and nothing
    // stays; then a block put back into the spot while it still animates stops the animation being drawn
    private static void breakSpeeds(Script s) {
        int[] base = new int[4];
        for (String style : Break.STYLES) {
            for (int speed : new int[] {50, 150}) {
                String name = "breaks-" + style + "-speed" + speed;
                s.server(srv -> {
                    cmd(srv, "fill -2 " + Y + " 0 2 " + (Y + 2) + " 1 minecraft:air");
                    cmd(srv, "setblock 0 " + Y + " 0 minecraft:bookshelf");
                    cmd(srv, "kill @e[type=item]");
                }).waitTicks(15).run(mc -> {
                    Config.get().breakStyle = style;
                    Config.get().breakStrength = 100;
                    Config.get().breakSpeed = speed;
                    base[0] = Bursts.started;
                    base[1] = Bursts.claimed;
                    base[2] = Bursts.watchdogs;
                    Bursts.latestReveal = 0;
                    SelfTest.startCapture(name, 90);
                }).waitTicks(3).server(srv -> cmd(srv, "setblock 0 " + Y + " 0 minecraft:air destroy")).waitTicks(45).check(name, mc -> {
                    SelfTest.stopCapture();
                    int started = Bursts.started - base[0], claimed = Bursts.claimed - base[1], dogs = Bursts.watchdogs - base[2];
                    SnappyBlocks.LOG.info("[selftest] {}: latest reveal {} ticks, {} claimed", name, r2(Bursts.latestReveal), claimed);
                    if (started != 1) return "bursts " + started + " of 1";
                    if (claimed < 1 || dogs > 0) return "claimed " + claimed + ", " + dogs + " by watchdog";
                    if (speed < 100 && Bursts.latestReveal > 8) return "a drop planned for tick " + Bursts.latestReveal;
                    return Bursts.hiddenDrops() > 0 || Bursts.active() > 0 ? Bursts.hiddenDrops() + " drops hidden, " + Bursts.active() + " bursts left" : null;
                });
            }
        }
        s.server(srv -> {
            cmd(srv, "setblock 0 " + Y + " 0 minecraft:bookshelf");
            cmd(srv, "kill @e[type=item]");
        }).waitTicks(15).run(mc -> {
            Config.get().breakSpeed = 50;
            base[3] = Bursts.covered;
        }).server(srv -> cmd(srv, "setblock 0 " + Y + " 0 minecraft:air destroy")).waitTicks(3)
            .server(srv -> cmd(srv, "setblock 0 " + Y + " 0 minecraft:stone")).waitTicks(4)
            .check("breaks-replaced", mc -> Bursts.covered - base[3] == 1 ? null : (Bursts.covered - base[3]) + " bursts covered by the new block")
            .waitTicks(30);
    }

    // a placement slowed and sped up pops for that long, hands off to the mesh and never needs the watchdog
    private static void popSpeeds(Script s) {
        int[] base = new int[3];
        BlockPos under = new BlockPos(0, Y - 1, 0);
        for (int speed : new int[] {40, 150}) {
            String name = "pop-speed" + speed;
            s.server(srv -> {
                cmd(srv, "fill -4 " + Y + " -2 4 " + (Y + 3) + " 2 minecraft:air");
                cmd(srv, "tp @p 0.5 " + Y + " -2.5 0 35");
                cmd(srv, "gamemode creative @p");
                cmd(srv, "item replace entity @p weapon.mainhand with minecraft:bricks 64");
            }).waitTicks(20).run(mc -> {
                Config.get().popSpeed = speed;
                base[0] = Pops.started;
                base[1] = Pops.handedOff;
                base[2] = Pops.watchdogs;
                Pops.maxLife = 0;
                SelfTest.startCapture(name, 60);
                ScaleScenes.place(mc, under, Direction.UP);
            }).waitTicks(30).check(name, mc -> {
                SelfTest.stopCapture();
                int started = Pops.started - base[0], handed = Pops.handedOff - base[1], dogs = Pops.watchdogs - base[2];
                double want = 5 * 100.0 / speed;
                SnappyBlocks.LOG.info("[selftest] {}: copy stood in for {} ticks (pop {})", name, r2(Pops.maxLife), r2(want));
                if (started != 1 || handed != 1 || dogs > 0) return started + " popped, " + handed + " handed off, " + dogs + " watchdog";
                return Pops.maxLife >= want - 0.01 && Pops.maxLife <= want + 5 ? null : "a pop of " + want + " ticks lasted " + Pops.maxLife;
            });
        }
        s.run(mc -> Config.get().popSpeed = 100).server(srv -> cmd(srv, "fill -4 " + Y + " -2 4 " + (Y + 3) + " 2 minecraft:air"));
    }

    private static void burst(Script s) {
        String[] blocks = {"dirt", "stone", "oak_log", "glass", "oak_planks"};
        int drops = 4; // glass drops nothing
        int[] base = new int[4];
        s.server(srv -> {
            cmd(srv, "fill -4 " + Y + " -2 4 " + (Y + 3) + " 2 minecraft:air");
            cmd(srv, "kill @e[type=item]");
            cmd(srv, "tp @p 0.5 " + Y + " -3.0 0 45");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "gamerule send_command_feedback false");
            for (int i = 0; i < blocks.length; i++) cmd(srv, "setblock " + (i - 2) + " " + Y + " 0 minecraft:" + blocks[i]);
        }).waitTicks(20).run(mc -> {
            base[0] = Bursts.started;
            base[1] = Bursts.claimed;
            base[2] = Bursts.revealed;
            base[3] = Bursts.watchdogs;
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            SelfTest.startCapture("burst", 240);
        });
        for (int i = 0; i < blocks.length; i++) {
            int x = i - 2;
            s.server(srv -> cmd(srv, "setblock " + x + " " + Y + " 0 minecraft:air destroy")).waitTicks(12);
        }
        s.check("burst_vanilla_renderers", mc -> !Pops.modRenderer(Blocks.CHEST.defaultBlockState()) && !Pops.modRenderer(Blocks.LECTERN.defaultBlockState())
            ? null : "a vanilla block entity block would skip its burst");
        s.waitTicks(30).check("burst_server", mc -> {
            int started = Bursts.started - base[0], claimed = Bursts.claimed - base[1], revealed = Bursts.revealed - base[2], dogs = Bursts.watchdogs - base[3];
            SnappyBlocks.LOG.info("[selftest] burst server: {} bursts, {} claimed, {} revealed, {} watchdog, {} live, {} hidden", started, claimed, revealed, dogs,
                Bursts.active(), Bursts.hiddenDrops());
            if (started != blocks.length) return "bursts " + started + " of " + blocks.length;
            if (claimed != drops) return "claimed " + claimed + " of " + drops + " drops";
            if (revealed != claimed || dogs > 0) return "revealed " + revealed + " of " + claimed + ", " + dogs + " by watchdog";
            if (Bursts.hiddenDrops() > 0) return Bursts.hiddenDrops() + " drops still hidden";
            if (Bursts.meshWaits > 0) return Bursts.meshWaits + " bursts started by the watchdog (no remesh within 150 ms)";
            return null;
        });
        BlockPos dirt = new BlockPos(0, Y, -1);
        s.server(srv -> {
            cmd(srv, "kill @e[type=item]");
            cmd(srv, "setblock 0 " + Y + " -1 minecraft:dirt");
        }).waitTicks(10).run(mc -> {
            TestCompat.selectSlot(mc.player, 8);
            base[0] = Bursts.started;
            base[1] = Bursts.claimed;
            base[3] = Bursts.watchdogs;
        }).waitTicks(4).run(mc -> {
            aim(mc, dirt);
            SelfTest.attack = true;
        }).until("dirt to break", 200, mc -> {
            aim(mc, dirt);
            if (!mc.level.getBlockState(dirt).isAir()) return false;
            SelfTest.attack = false;
            return true;
        }).waitTicks(30).check("burst_predicted", mc -> {
            SelfTest.stopCapture();
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            int started = Bursts.started - base[0], claimed = Bursts.claimed - base[1], dogs = Bursts.watchdogs - base[3];
            if (started != 1) return "bursts " + started + " of 1";
            if (claimed != 1 || dogs > 0) return "claimed " + claimed + " of 1, " + dogs + " by watchdog";
            return null;
        });
    }

    /** Holds the attack button on {@code at} until it is gone (or {@code timeout} ticks pass). */
    static void mine(Script s, BlockPos at, int timeout) {
        s.run(mc -> {
            aim(mc, at);
            SelfTest.attack = true;
        }).until("mining " + at, timeout, mc -> {
            aim(mc, at);
            if (!mc.level.getBlockState(at).isAir()) return false;
            SelfTest.attack = false;
            return true;
        });
    }

    static void clearArea(MinecraftServer srv) {
        cmd(srv, "fill -6 " + Y + " -2 6 " + (Y + 3) + " 6 minecraft:air");
        cmd(srv, "kill @e[type=!player]");
        cmd(srv, "gamerule send_command_feedback false");
    }

    static String item(double x, double y, double z, String id, int count, String extra) {
        return "summon item " + x + " " + y + " " + z + " {Item:{id:\"minecraft:" + id + "\",count:" + count + "},PickupDelay:32767" + extra + "}";
    }

    /**
     * PRD §5.4 landing and Q-throw: single items dropped onto stone, wool and grass squash, hop and play the block's step
     * sound; one dropped into water and a crowd of 20 in one cell don't. A Q press throws from the hand.
     */
    private static void landing(Script s) {
        int[] base = new int[3];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 30");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
            cmd(srv, "setblock 2 " + (Y - 1) + " 2 minecraft:white_wool");
            cmd(srv, "setblock -2 " + (Y - 1) + " 2 minecraft:grass_block");
            cmd(srv, "setblock 4 " + (Y - 1) + " 4 minecraft:water");
        }).waitTicks(20).run(mc -> {
            base[0] = ItemFx.landings;
            base[1] = ItemFx.sounds;
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            SelfTest.startCapture("landing", 60);
        }).server(srv -> {
            cmd(srv, item(0.5, Y + 3.5, 2.5, "stone", 1, ""));
            cmd(srv, item(2.5, Y + 3.5, 2.5, "apple", 1, ""));
            cmd(srv, item(-1.5, Y + 3.5, 2.5, "bone", 1, ""));
            cmd(srv, item(4.5, Y + 3.5, 4.5, "stick", 1, ""));
            for (int i = 0; i < 20; i++) cmd(srv, item(-3.5 + i * 0.01, Y + 3.5, 5.5, "cobblestone", 64, ""));
        }).waitTicks(50).check("landing_hop", mc -> {
            SelfTest.stopCapture();
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            int landed = ItemFx.landings - base[0], sounds = ItemFx.sounds - base[1];
            SnappyBlocks.LOG.info("[selftest] landing: {} landings, {} sounds, {} tracked", landed, sounds, ItemFx.tracked);
            if (landed != 3) return landed + " landings (3 expected: stone, wool, grass; none in water or the crowd)";
            return sounds == 3 ? null : sounds + " landing sounds";
        }).server(srv -> {
            cmd(srv, "kill @e[type=item]");
            cmd(srv, "item replace entity @p hotbar.0 with minecraft:stone 8");
        }).waitTicks(10).run(mc -> {
            TestCompat.selectSlot(mc.player, 0);
            base[2] = ItemFx.thrown;
            TestCompat.drop(mc);
        }).waitTicks(10).check("landing_throw", mc -> ItemFx.thrown - base[2] == 1 ? null : (ItemFx.thrown - base[2]) + " throws from the hand")
            .server(srv -> cmd(srv, "kill @e[type=item]"));
    }

    /** PRD §5.4 merge: two stacks of the same item side by side merge; the vanished one slides into the other. */
    private static void merge(Script s) {
        int[] base = new int[2];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 30");
        }).waitTicks(20).run(mc -> {
            base[0] = Ghosts.merges;
            base[1] = Ghosts.despawns;
        }).server(srv -> {
            // an infinite pickup delay (32767) stops vanilla merging; 200 ticks keeps them out of our hands
            cmd(srv, "summon item 0.3 " + Y + " 1.5 {Item:{id:\"minecraft:stone\",count:3},PickupDelay:200}");
            cmd(srv, "summon item 0.7 " + Y + " 1.5 {Item:{id:\"minecraft:stone\",count:5},PickupDelay:200}");
        }).waitTicks(60).check("merge_slide", mc -> {
            int merged = Ghosts.merges - base[0], gone = Ghosts.despawns - base[1];
            long stacks = mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mc.player.getBoundingBox().inflate(6)).size();
            if (stacks != 1) return stacks + " stacks left (the server didn't merge)";
            return merged == 1 && gone == 0 ? null : merged + " merge slides, " + gone + " despawn shrinks";
        }).server(srv -> cmd(srv, "kill @e[type=item]"));
    }

    /** PRD §5.4 removal without a take packet: an item at the end of its life shrinks out where it lay. */
    private static void despawn(Script s) {
        int[] base = new int[2];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 30");
        }).waitTicks(20).run(mc -> {
            base[0] = Ghosts.merges;
            base[1] = Ghosts.despawns;
        }).server(srv -> cmd(srv, item(0.5, Y, 1.5, "apple", 1, ",Age:5980"))).waitTicks(50).check("despawn_shrink", mc -> {
            int merged = Ghosts.merges - base[0], gone = Ghosts.despawns - base[1];
            long left = mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mc.player.getBoundingBox().inflate(6)).size();
            if (left != 0) return "the apple didn't despawn";
            if (Ghosts.active() != 0) return Ghosts.active() + " ghosts left";
            return gone == 1 && merged == 0 ? null : gone + " despawn shrinks, " + merged + " merge slides";
        });
    }

    /** PRD §5.4 scale: 1000 full stacks; effects run on the 64 nearest only, and /kill makes at most 64 ghosts. */
    private static void farm(Script s) {
        int[] base = new int[1];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 30");
            for (int x = 0; x < 10; x++) for (int z = 0; z < 10; z++) for (int i = 0; i < 10; i++)
                cmd(srv, item(-4.5 + x + i * 0.05, Y + 0.5, 1.5 + z, "cobblestone", 64, ""));
        }).waitTicks(40).check("farm1000_cap", mc -> {
            long n = mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mc.player.getBoundingBox().inflate(16)).size();
            SnappyBlocks.LOG.info("[selftest] farm: {} items, {} tracked", n, ItemFx.tracked);
            if (n < 1000) return "only " + n + " items";
            return ItemFx.tracked <= 64 ? null : ItemFx.tracked + " items tracked";
        }).run(mc -> base[0] = Ghosts.despawns).server(srv -> cmd(srv, "kill @e[type=item]")).waitTicks(1).check("farm1000_kill", mc -> {
            int ghosts = Ghosts.active();
            return ghosts > 0 && ghosts <= 64 ? null : ghosts + " ghosts after /kill";
        }).waitTicks(10).check("farm1000_clear", mc -> Ghosts.active() == 0 ? null : Ghosts.active() + " ghosts left");
    }

    /**
     * PRD §5.5 pickup: in first person with the HUD on, a pickup flies into the slot the server put it in (a partial
     * stack in hotbar slot 3 here), and the slot bumps when it arrives; into an empty slot the new stack shows only then.
     * In third person it arcs to the chest. Frames go to out/frames/pickup (HUD shown).
     */
    private static void pickup(Script s) {
        int[] base = new int[6];
        Runnable snap = () -> {
            base[0] = Ghosts.pickups;
            base[1] = Ghosts.slotFlights;
            base[2] = Ghosts.slotBumps;
            base[3] = Ghosts.hiddenSlots;
            base[4] = Ghosts.retargets;
        };
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 30");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
            cmd(srv, "item replace entity @p hotbar.3 with minecraft:stone 10");
            cmd(srv, "item replace entity @p hotbar.0 with minecraft:stick");
        }).waitTicks(20).run(mc -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            TestCompat.selectSlot(mc.player, 0);
            snap.run();
        }).server(srv -> {
            // in view ahead of the player, out of reach until the step forward
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 55");
            cmd(srv, "summon item 0.5 " + Y + " 0.6 {Item:{id:\"minecraft:stone\",count:4},PickupDelay:0}");
        }).waitTicks(20).run(mc -> {
            mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            SelfTest.startCapture("pickup", 60);
        }).waitTicks(3)
            .server(srv -> cmd(srv, "tp @p 0.5 " + Y + " -0.5 0 55"))
            .waitTicks(40).check("pickup_slot", mc -> {
                SelfTest.stopCapture();
                mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.FULL);
                int picks = Ghosts.pickups - base[0], flights = Ghosts.slotFlights - base[1], bumps = Ghosts.slotBumps - base[2];
                SnappyBlocks.LOG.info("[selftest] pickup: {} pickups, {} slot flights to {}, {} bumps, {} retargets", picks, flights, Ghosts.lastSlot,
                    bumps, Ghosts.retargets - base[4]);
                if (mc.player.getInventory().getItem(3).getCount() != 14) return "slot 3 holds " + mc.player.getInventory().getItem(3);
                if (picks != 1 || flights != 1) return picks + " pickups, " + flights + " slot flights";
                if (Ghosts.lastSlot != 3) return "flew to slot " + Ghosts.lastSlot;
                return bumps == 1 ? null : bumps + " slot bumps";
            }).run(mc -> snap.run()).server(srv -> cmd(srv, "summon item 0.5 " + Y + " -1.4 {Item:{id:\"minecraft:apple\",count:1},PickupDelay:10}"))
            .waitTicks(40).check("pickup_empty_slot", mc -> {
                int flights = Ghosts.slotFlights - base[1], hidden = Ghosts.hiddenSlots - base[3], bumps = Ghosts.slotBumps - base[2];
                if (!mc.player.getInventory().getItem(1).is(net.minecraft.world.item.Items.APPLE)) return "apple went to " + mc.player.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE));
                if (Ghosts.hiddenSlot(mc.player.getInventory().getItem(1))) return "slot 1 still hidden";
                return flights == 1 && hidden == 1 && bumps == 1 && Ghosts.lastSlot == 1 ? null
                    : flights + " flights, " + hidden + " hidden slots, " + bumps + " bumps, slot " + Ghosts.lastSlot;
            }).run(mc -> {
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                snap.run();
            }).server(srv -> cmd(srv, "summon item 0.5 " + Y + " -1.4 {Item:{id:\"minecraft:stone\",count:1},PickupDelay:10}"))
            .waitTicks(40).check("pickup_third_person", mc -> {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                int picks = Ghosts.pickups - base[0], flights = Ghosts.slotFlights - base[1];
                return picks == 1 && flights == 0 && Ghosts.active() == 0 ? null : picks + " pickups, " + flights + " slot flights, " + Ghosts.active() + " live";
            });
    }

    /**
     * GitHub issue 3: pickups while walking. The player sprints forward over stone items laid out along the way, in first
     * person with the HUD on; each one must end on its hotbar slot (the second half of its flight stays within 0.2 of the slot, in screen
     * widths); before the fix a sprinting player saw them swing 0.4-0.5 off it and under the screen's bottom edge.
     * Per item: frames, frames in view, the first/middle/last position in screen space, and the widest gap to the slot
     * over the second half of the flight. Frames go to out/frames/pickupwalk (HUD shown).
     */
    private static void pickupWalk(Script s) {
        int[] base = new int[2];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -10.0 0 0");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
            cmd(srv, "item replace entity @p hotbar.3 with minecraft:stone 10");
            cmd(srv, "item replace entity @p hotbar.0 with minecraft:stick");
        }).waitTicks(20).run(mc -> {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            TestCompat.selectSlot(mc.player, 0);
            mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
            base[0] = Ghosts.pickups;
            base[1] = Ghosts.slotFlights;
            Ghosts.trace.clear();
            Ghosts.record = true;
            SelfTest.startCapture("pickupwalk", 100);
        }).server(srv -> {
            for (int z = -6; z <= 6; z += 4) cmd(srv, "summon item 0.5 " + Y + " " + z + ".5 {Item:{id:\"minecraft:stone\",count:1},PickupDelay:0}");
        }).run(mc -> {
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(true);
        }).waitTicks(75).run(mc -> {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            Ghosts.record = false;
            SelfTest.stopCapture();
            mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.FULL);
        }).waitTicks(10).check("pickupwalk_slot", mc -> {
            int picks = Ghosts.pickups - base[0], flights = Ghosts.slotFlights - base[1];
            java.util.Map<Integer, List<double[]>> by = new java.util.TreeMap<>();
            for (double[] r : Ghosts.trace) by.computeIfAbsent((int) r[0], k -> new ArrayList<>()).add(r);
            double worst = 0;
            int hidden = 0;
            for (List<double[]> f : by.values()) {
                int inView = 0;
                double gap = 0;
                for (double[] r : f) {
                    if (r[4] > 0 && Math.abs(r[2]) <= 1 && Math.abs(r[3]) <= 1) inView++;
                    if (r[1] >= 0.5) gap = Math.max(gap, r[4] > 0 ? Math.hypot(r[2] - r[5], r[3] - r[6]) : 9);
                }
                double[] a = f.get(0), m = f.get(f.size() / 2), z = f.get(f.size() - 1);
                StringBuilder path = new StringBuilder();
                for (double[] r : f) path.append(String.format(java.util.Locale.ROOT, " %.2f:e%.2f:(%.2f,%.2f)->t(%.2f,%.2f)", r[1], r[9], r[2], r[3], r[7], r[8]));
                SnappyBlocks.LOG.info("[selftest] pickupwalk path {}:{}", (int) f.get(0)[0], path);
                SnappyBlocks.LOG.info("[selftest] pickupwalk item {}: {} frames, {} in view; ndc first ({}, {}) mid ({}, {}) last ({}, {}) slot ({}, {}); gap in 2nd half {}",
                    (int) a[0], f.size(), inView, r2(a[2]), r2(a[3]), r2(m[2]), r2(m[3]), r2(z[2]), r2(z[3]), r2(z[5]), r2(z[6]), r2(gap));
                worst = Math.max(worst, gap);
                if (inView * 2 < f.size()) hidden++; // the start can be under the bottom edge: informational
            }
            SnappyBlocks.LOG.info("[selftest] pickupwalk: {} pickups, {} slot flights, {} items traced, worst gap {}, {} mostly out of view", picks, flights, by.size(), r2(worst), hidden);
            if (picks < 4 || flights < 4) return picks + " pickups, " + flights + " slot flights";
            return worst > 0.2 ? "a flight stayed " + r2(worst) + " (screen widths) from its slot in the second half" : null;
        });
    }

    private static double r2(double v) {
        return Math.round(v * 100) / 100.0;
    }

    /**
     * PRD §5.2: mining stone by hand pulses on every hit (the first one locally, then the server's 2020s), and the pulse
     * ends when the block breaks. Frames go to out/frames/pulse.
     */
    private static void pulse(Script s) {
        BlockPos at = new BlockPos(0, Y, 0);
        int[] base = new int[4];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "setblock 0 " + Y + " 0 " + System.getProperty("snappy_blocks.selftest.block", "minecraft:stone"));
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 30");
            if (Boolean.getBoolean("snappy_blocks.selftest.cave")) {
                cmd(srv, "fill -4 " + (Y + 3) + " -6 4 " + (Y + 3) + " 4 minecraft:stone");
                cmd(srv, "fill -4 " + (Y + 3) + " -6 -4 " + Y + " 4 minecraft:stone");
                cmd(srv, "fill 4 " + (Y + 3) + " -6 4 " + Y + " 4 minecraft:stone");
                cmd(srv, "fill -4 " + (Y + 3) + " -6 4 " + Y + " -6 minecraft:stone");
                if (!Boolean.getBoolean("snappy_blocks.selftest.notorch")) cmd(srv, "setblock 2 " + (Y + 1) + " -2 minecraft:torch");
            }
            if (Boolean.getBoolean("snappy_blocks.selftest.embed")) {
                cmd(srv, "fill -1 " + (Y - 1) + " 0 1 " + (Y + 1) + " 1 minecraft:deepslate");
                cmd(srv, "fill -1 " + (Y - 1) + " -1 -1 " + (Y + 1) + " -1 minecraft:deepslate");
                cmd(srv, "fill 1 " + (Y - 1) + " -1 1 " + (Y + 1) + " -1 minecraft:deepslate");
                cmd(srv, "fill -1 " + (Y + 1) + " -1 1 " + (Y + 1) + " -1 minecraft:deepslate");
                cmd(srv, "fill -1 " + (Y - 1) + " -1 1 " + (Y - 1) + " -1 minecraft:deepslate");
                cmd(srv, "setblock 0 " + Y + " 0 " + System.getProperty("snappy_blocks.selftest.block", "minecraft:stone"));
            }
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
        }).waitTicks(20).run(mc -> {
            Config.get().pulseStyle = System.getProperty("snappy_blocks.selftest.style", "pulse");
            TestCompat.selectSlot(mc.player, 8);
            base[0] = Pulses.started;
            base[1] = Probe.hitEvents;
            base[2] = Probe.cracks;
            base[3] = Probe.outlines;
        }).waitTicks(6).check("pulse_outline", mc -> {
            // vanilla draws no selection outline with the HUD hidden, so this runs before the capture hides it
            return Probe.outlines == base[3] ? "the selection-outline hook never ran on the targeted block" : null;
        }).run(mc -> {
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            SelfTest.startCapture("pulse", 120);
        }).waitTicks(4);
        if (Boolean.getBoolean("snappy_blocks.selftest.still")) {
            // no mining: the camera stays put and no crack is drawn, so a pulse copy can be compared with the plain block
            s.run(mc -> aim(mc, at));
            for (int i = 0; i < 8; i++) {
                s.run(mc -> Pulses.hit(at, net.minecraft.core.Direction.NORTH)).waitTicks(12);
            }
        } else {
            mine(s, at, 400);
        }
        s.waitTicks(10).check("pulse_hits", mc -> {
            SelfTest.stopCapture();
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            if (Boolean.getBoolean("snappy_blocks.selftest.still")) return null;
            int pulses = Pulses.started - base[0], hits = Probe.hitEvents - base[1];
//? if <26.3 {
            /*hits = pulses; // no server hit events before 1.21.2: the player's own hits are the pulses
            *///?}
            SnappyBlocks.LOG.info("[selftest] pulse: {} pulses for {} server hits, {} live", pulses, hits, Pulses.active());
            if (ShaderPack.active() && Tune.get("pulse.shaded") < 0.5) {
                if (pulses > 0) return pulses + " pulse copies drawn under a shader pack";
            } else {
                if (hits < 10) return "only " + hits + " server hits";
                if (pulses < hits) return pulses + " pulses for " + hits + " hits";
            }
            if (Pulses.active() > 0) return Pulses.active() + " pulses left after the break";
            if (Probe.cracks == base[2]) return "the crack-overlay hook never ran while mining";
            return null;
        });
    }

    // the mining animations. First one block mined for real with Shake in a wall (the server's hit events, the crack drawn
    // with the shaking copy, nothing left once it breaks); then every animation on a free-standing block and on one in a
    // wall, hit by call so the camera stays put. The real one sits a block higher than other scenes mine: vanilla sends
    // no new start (and so no hit events) for the very spot it mined last
    private static void mining(Script s) {
        BlockPos spot = new BlockPos(0, Y, 0), higher = spot.above();
        int[] base = new int[3];
        for (int round = 0; round < 1 + Pulses.STYLES.length * 2; round++) {
            boolean real = round == 0;
            String style = real ? "shake" : Pulses.STYLES[(round - 1) / 2];
            boolean wall = real || round % 2 == 0;
            String name = "mining-" + style + (wall ? "-wall" : "-open") + (real ? "-mined" : "");
            BlockPos at = real ? higher : spot;
            s.server(srv -> {
                clearArea(srv);
                cmd(srv, "fill -2 " + Y + " 0 2 " + (Y + 2) + " 1 minecraft:" + (wall ? "deepslate" : "air"));
                cmd(srv, "setblock 0 " + at.getY() + " 0 minecraft:stone");
                cmd(srv, "tp @p 1.5 " + Y + " -1.7 28 27");
                cmd(srv, "gamemode survival @p");
                cmd(srv, "clear @p");
            }).waitTicks(20).run(mc -> {
                Config.get().pulseStyle = style;
                TestCompat.selectSlot(mc.player, 8);
                base[0] = Pulses.started;
                base[1] = Probe.cracks;
                base[2] = Pulses.hid;
                Pulses.watchdogs = 0;
                if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                aim(mc, at);
            }).waitTicks(4).run(mc -> SelfTest.startCapture(name, 90));
            if (real) {
                mine(s, at, 400);
            } else {
                for (int i = 0; i < 6; i++) s.run(mc -> Pulses.hit(at, net.minecraft.core.Direction.NORTH)).waitTicks(4);
            }
            s.waitTicks(12).check(name, mc -> {
                SelfTest.stopCapture();
                if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                int pulses = Pulses.started - base[0];
                if (pulses < (real ? 8 : 6)) return "only " + pulses + " pulses";
                if (style.equals("shake") && Pulses.hid == base[2]) return "the shaking block was never taken out of the mesh";
                if (Pulses.active() > 0 || !io.github.profetgit.snappyblocks.pop.Hidden.isEmpty()) return Pulses.active() + " pulses left, or a block still hidden";
                if (Pulses.watchdogs > 0) return Pulses.watchdogs + " copies no mesh took over";
                if (real && Probe.cracks == base[1]) return "the crack-overlay hook never ran";
                return null;
            });
        }
        flowing(s, spot);
        quicker(s, spot);
        s.run(mc -> {
            Config.get().pulseStyle = "pulse";
            Config.get().pulseSpeed = 100;
        }).server(srv -> platform(srv));
    }

    // above speed 100 every hit still has its own movement, over sooner, and the block is put back as before
    private static void quicker(Script s, BlockPos at) {
        int[] base = new int[1];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "setblock 0 " + at.getY() + " 0 minecraft:stone");
            cmd(srv, "tp @p 1.5 " + Y + " -1.7 28 27");
        }).waitTicks(20).run(mc -> {
            Config.get().pulseStyle = "shake";
            Config.get().pulseSpeed = 150;
            base[0] = Pulses.started;
            Pulses.watchdogs = 0;
            aim(mc, at);
        }).waitTicks(4);
        for (int i = 0; i < 6; i++) s.run(mc -> Pulses.hit(at, net.minecraft.core.Direction.NORTH)).waitTicks(4);
        s.waitTicks(12).check("mining-shake-quick", mc -> {
            int pulses = Pulses.started - base[0];
            if (pulses != 6) return pulses + " movements for 6 hits";
            return Pulses.active() > 0 || !io.github.profetgit.snappyblocks.pop.Hidden.isEmpty() ? Pulses.active() + " pulses left, or a block still hidden"
                : Pulses.watchdogs > 0 ? Pulses.watchdogs + " copies no mesh took over" : null;
        });
    }

    // below speed 100 a block has one movement for all its hits, early or late ones too: it never restarts or snaps
    // (the fastest its shape changes per tick stays low), and it comes to rest after the last one
    private static void flowing(Script s, BlockPos at) {
        int[] gaps = {4, 4, 3, 7, 4, 4, 5, 4};
        double[] most = {0.01, 0.15, 0.1};
        int[] base = new int[1];
        for (int i = 0; i < Pulses.STYLES.length; i++) {
            String style = Pulses.STYLES[i], name = "mining-" + style + "-slow";
            double limit = most[i];
            s.server(srv -> {
                clearArea(srv);
                cmd(srv, "setblock 0 " + at.getY() + " 0 minecraft:stone");
                cmd(srv, "tp @p 1.5 " + Y + " -1.7 28 27");
            }).waitTicks(20).run(mc -> {
                Config.get().pulseStyle = style;
                Config.get().pulseSpeed = 25;
                base[0] = Pulses.started;
                Pulses.watchdogs = 0;
                Pulses.fastestStep = 0;
                if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                aim(mc, at);
            }).waitTicks(4).run(mc -> SelfTest.startCapture(name, 150));
            for (int gap : gaps) s.run(mc -> Pulses.hit(at, net.minecraft.core.Direction.NORTH)).waitTicks(gap);
            s.waitTicks(14).check(name, mc -> {
                SelfTest.stopCapture();
                if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                SnappyBlocks.LOG.info("[selftest] {}: fastest step {} per tick", name, r2(Pulses.fastestStep));
                int pulses = Pulses.started - base[0];
                if (pulses != 1) return pulses + " movements for one block";
                if (Pulses.fastestStep <= 0 || Pulses.fastestStep > limit) return "fastest step " + Pulses.fastestStep + " per tick (limit " + limit + ")";
                if (Pulses.active() > 0 || !io.github.profetgit.snappyblocks.pop.Hidden.isEmpty()) return Pulses.active() + " pulses left, or a block still hidden";
                return Pulses.watchdogs > 0 ? Pulses.watchdogs + " copies no mesh took over" : null;
            });
        }
    }

    /**
     * PRD §5.3 drops and budget: silk touch (the block's own item), fortune (a different item), a chest (its contents
     * fan out, 8 at most), glass (no drop, glass chips), a creative break (no drop), and a 54-block /fill destroy that the
     * per-tick budget caps.
     */
    private static void drops(Script s) {
        int[] base = new int[6];
        Runnable snap = () -> {
            base[0] = Bursts.started;
            base[1] = Bursts.claimed;
            base[2] = Bursts.watchdogs;
            base[3] = Bursts.lite;
            base[4] = Bursts.overBudget;
        };
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 30");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
            cmd(srv, "item replace entity @p hotbar.0 with minecraft:diamond_pickaxe[enchantments={silk_touch:1}]");
            cmd(srv, "item replace entity @p hotbar.1 with minecraft:diamond_pickaxe[enchantments={fortune:3}]");
            cmd(srv, "setblock -1 " + Y + " 0 minecraft:stone");
            cmd(srv, "setblock 1 " + Y + " 0 minecraft:diamond_ore");
        }).waitTicks(20).run(mc -> {
            TestCompat.selectSlot(mc.player, 0);
            snap.run();
        }).waitTicks(4);
        mine(s, new BlockPos(-1, Y, 0), 200);
        s.waitTicks(20).check("drops_silk", mc -> {
            int bursts = Bursts.started - base[0], claimed = Bursts.claimed - base[1];
            long stone = mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mc.player.getBoundingBox().inflate(6),
                e -> e.getItem().is(net.minecraft.world.item.Items.STONE)).size();
            if (bursts != 1 || claimed != 1) return bursts + " bursts, " + claimed + " claimed";
            return stone == 1 ? null : "silk touch dropped " + stone + " stone items";
        }).run(mc -> {
            TestCompat.selectSlot(mc.player, 1);
            snap.run();
        }).waitTicks(4);
        mine(s, new BlockPos(1, Y, 0), 200);
        s.waitTicks(20).check("drops_fortune", mc -> {
            int bursts = Bursts.started - base[0], claimed = Bursts.claimed - base[1];
            return bursts == 1 && claimed == 1 ? null : bursts + " bursts, " + claimed + " claimed";
        });
        StringBuilder items = new StringBuilder();
        String[] kinds = {"apple", "stick", "dirt", "stone", "bone", "string", "feather", "coal", "flint", "clay_ball", "wheat", "bread"};
        for (int i = 0; i < kinds.length; i++) items.append(i == 0 ? "" : ",").append("{Slot:").append(i).append("b,id:\"minecraft:").append(kinds[i]).append("\",count:1}");
        s.server(srv -> {
            cmd(srv, "kill @e[type=item]");
            cmd(srv, "setblock 0 " + Y + " 1 minecraft:chest{Items:[" + items + "]}");
            cmd(srv, "setblock 2 " + Y + " 1 minecraft:glass");
        }).waitTicks(20).run(mc -> {
            snap.run();
            Bursts.lastFanSpread = 0;
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            SelfTest.startCapture("drops", 80);
        }).server(srv -> cmd(srv, "setblock 0 " + Y + " 1 minecraft:air destroy")).waitTicks(30).check("drops_chest", mc -> {
            int bursts = Bursts.started - base[0], claimed = Bursts.claimed - base[1], dogs = Bursts.watchdogs - base[2];
            SnappyBlocks.LOG.info("[selftest] chest: {} bursts, {} claimed, fan {} ticks, {} watchdog", bursts, claimed, Bursts.lastFanSpread, dogs);
//? if <1.21.2 {
            /*if (bursts == 0) return null; // a chest is an entity-block shape before 1.21.2: the burst needs a model
            *///?}
            if (bursts != 1) return bursts + " bursts";
            if (claimed != 8) return "claimed " + claimed + " of 13 drops (8 expected)";
            if (Bursts.lastFanSpread < 3) return "fan spread " + Bursts.lastFanSpread + " ticks";
            return dogs == 0 ? null : dogs + " by watchdog";
        }).run(mc -> snap.run()).server(srv -> cmd(srv, "setblock 2 " + Y + " 1 minecraft:air destroy")).waitTicks(20).check("drops_glass", mc -> {
            SelfTest.stopCapture();
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            int bursts = Bursts.started - base[0], claimed = Bursts.claimed - base[1];
            if (bursts != 1 || claimed != 0) return bursts + " bursts, " + claimed + " claimed";
            return Bursts.lastMaterial == Chip.Material.GLASS ? null : "chips flew as " + Bursts.lastMaterial;
        });
        BlockPos dirt = new BlockPos(0, Y, -1);
        s.server(srv -> {
            cmd(srv, "kill @e[type=item]");
            cmd(srv, "gamemode creative @p");
            cmd(srv, "setblock 0 " + Y + " -1 minecraft:dirt");
        }).waitTicks(20).run(mc -> {
            snap.run();
            mc.gameMode.startDestroyBlock(dirt, Direction.UP);
        }).waitTicks(20).check("drops_creative", mc -> {
            int bursts = Bursts.started - base[0], claimed = Bursts.claimed - base[1];
            if (!mc.level.getBlockState(dirt).isAir()) return "dirt not broken";
            return bursts == 1 && claimed == 0 ? null : bursts + " bursts, " + claimed + " claimed";
        });
        s.server(srv -> {
            cmd(srv, "kill @e[type=item]");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "fill -4 " + Y + " 3 4 " + (Y + 1) + " 5 minecraft:dirt");
        }).waitTicks(20).run(mc -> snap.run()).server(srv -> cmd(srv, "fill -4 " + Y + " 3 4 " + (Y + 1) + " 5 minecraft:air destroy")).waitTicks(30)
            .check("drops_budget", mc -> {
                int bursts = Bursts.started - base[0], lite = Bursts.lite - base[3], over = Bursts.overBudget - base[4];
                SnappyBlocks.LOG.info("[selftest] budget: 54 breaks -> {} full, {} lite, {} vanilla only", bursts - lite, lite, over);
                if (bursts + over != 54) return (bursts + over) + " of 54 breaks seen";
                if (bursts - lite > 16) return (bursts - lite) + " full bursts (budget 8 per tick)";
                return lite > 0 ? null : "no lite bursts";
            }).server(srv -> cmd(srv, "kill @e[type=item]"));
    }

    /**
     * PRD §5.1, §5.3 denial: a break the server refuses grows back, a placement the server refuses (outside its world
     * border) shrinks out. The break: the client is shown dirt where the server has bedrock, so the predicted break is
     * corrected at its ack (syncBlockState), the same path as a claim plugin's refusal.
     */
    private static void deny(Script s) {
        BlockPos fake = new BlockPos(0, Y, 0);
        int[] base = new int[4];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "setblock 0 " + Y + " 0 minecraft:bedrock");
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 30");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
        }).waitTicks(20).run(mc -> {
            TestCompat.selectSlot(mc.player, 8);
            mc.level.setBlock(fake, Blocks.DIRT.defaultBlockState(), 3);
            base[0] = Bursts.denied;
            base[1] = Pops.regrows;
        }).waitTicks(10);
        s.run(mc -> {
            aim(mc, fake);
            SelfTest.attack = true;
        }).until("fake dirt to break", 200, mc -> {
            aim(mc, fake);
            if (!mc.level.getBlockState(fake).isAir()) return false;
            SelfTest.attack = false;
            return true;
        }).until("the server to put it back", 100, mc -> !mc.level.getBlockState(fake).isAir()).waitTicks(20).check("deny_break", mc -> {
            int denied = Bursts.denied - base[0], regrows = Pops.regrows - base[1];
            SnappyBlocks.LOG.info("[selftest] deny break: {} denied, {} regrown, now {}", denied, regrows, mc.level.getBlockState(fake));
            if (denied != 1 || regrows != 1) return denied + " denied, " + regrows + " regrown";
            return Pops.active() == 0 && Hidden.isEmpty() ? null : "pop left hidden";
        });
        BlockPos against = new BlockPos(5, Y - 1, 0), at = against.above();
        s.server(srv -> {
            cmd(srv, "setblock 0 " + Y + " 0 minecraft:air");
            cmd(srv, "worldborder center 0 0");
            cmd(srv, "worldborder set 8");
            cmd(srv, "tp @p 3.5 " + Y + " 0.5 90 40");
            cmd(srv, "item replace entity @p weapon.mainhand with minecraft:oak_planks 8");
        }).waitTicks(20).run(mc -> {
            // the client's border stays wide, so it predicts the placement the server refuses
            mc.level.getWorldBorder().setSize(5.9999968E7);
            base[2] = Pops.denied;
            base[3] = Bursts.fades;
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(against).add(0, 0.5, 0), Direction.UP, against, false));
        }).waitTicks(20).check("deny_place", mc -> {
            int denied = Pops.denied - base[2], fades = Bursts.fades - base[3];
            if (!mc.level.getBlockState(at).isAir()) return "the planks stayed: " + mc.level.getBlockState(at);
            return denied == 1 && fades == 1 ? null : denied + " denied, " + fades + " faded";
        }).server(srv -> cmd(srv, "worldborder set 59999968"));
    }

    /**
     * PRD §5.3 what counts as a break: a sheep's grass-to-dirt (2001, then a change to dirt) never bursts; a golem built
     * from blocks bursts each block it takes, with nothing claimed; a torch a piston destroys bursts and its drop comes
     * out of it (the client clears the torch's spot before the piston head moves in).
     */
    private static void events(Script s) {
        int[] base = new int[2];
        BlockPos grass = new BlockPos(-3, Y - 1, 0);
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -3.0 0 30");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "setblock -3 " + (Y - 1) + " 0 minecraft:grass_block");
        }).waitTicks(20).run(mc -> {
            base[0] = Bursts.started;
            base[1] = Bursts.claimed;
        }).server(srv -> {
            ServerLevel l = srv.overworld();
            l.levelEvent(2001, grass, net.minecraft.world.level.block.Block.getId(Blocks.GRASS_BLOCK.defaultBlockState()));
            l.setBlockAndUpdate(grass, Blocks.DIRT.defaultBlockState());
        }).waitTicks(10).check("events_sheep", mc -> Bursts.started == base[0] ? null : (Bursts.started - base[0]) + " bursts for grass to dirt");
        s.server(srv -> {
            cmd(srv, "setblock 0 " + Y + " 2 minecraft:iron_block");
            cmd(srv, "setblock 0 " + (Y + 1) + " 2 minecraft:iron_block");
            cmd(srv, "setblock -1 " + (Y + 1) + " 2 minecraft:iron_block");
            cmd(srv, "setblock 1 " + (Y + 1) + " 2 minecraft:iron_block");
        }).waitTicks(20).run(mc -> {
            base[0] = Bursts.started;
            base[1] = Bursts.claimed;
        }).server(srv -> cmd(srv, "setblock 0 " + (Y + 2) + " 2 minecraft:carved_pumpkin[facing=north]")).waitTicks(20).check("events_golem", mc -> {
            int bursts = Bursts.started - base[0], claimed = Bursts.claimed - base[1];
            if (!mc.level.getBlockState(new BlockPos(0, Y, 2)).isAir()) return "no golem built";
            return bursts == 4 && claimed == 0 ? null : bursts + " bursts, " + claimed + " claimed";
        }).server(srv -> {
            cmd(srv, "kill @e[type=iron_golem]");
            cmd(srv, "setblock 2 " + Y + " -1 minecraft:piston[facing=east]");
            cmd(srv, "setblock 3 " + Y + " -1 minecraft:torch");
        }).waitTicks(20).run(mc -> {
            base[0] = Bursts.started;
            base[1] = Bursts.claimed;
        }).server(srv -> cmd(srv, "setblock 1 " + Y + " -1 minecraft:redstone_block")).waitTicks(20).check("events_piston", mc -> {
            int bursts = Bursts.started - base[0], claimed = Bursts.claimed - base[1];
            long torches = mc.level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mc.player.getBoundingBox().inflate(8),
                e -> e.getItem().is(net.minecraft.world.item.Items.TORCH)).size();
            if (torches != 1) return torches + " torch drops (piston didn't break it?)";
//? if >=1.21.2 {
            return bursts == 1 && claimed == 1 ? null : bursts + " bursts, " + claimed + " claimed";
//?} else {
/*            // before 1.21.2 a piston sends no level event for the block it destroys, so there is nothing to burst on
            return bursts == 0 ? null : bursts + " bursts without a level event";
*///?}
        }).server(srv -> clearArea(srv));
    }

    /**
     * PRD §5.1 render paths: a chest and a banner (renderer only) pop through the renderer's pose; a furnace and a
     * barrel (mesh only) take the hide path; an enchanting table (mesh and renderer) places without a pop.
     */
    private static void bepop(Script s) {
        String[] items = {"chest", "white_banner", "furnace", "barrel", "enchanting_table"};
        int[] base = new int[3];
        s.server(srv -> {
            clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -3.0 0 40");
            cmd(srv, "gamemode creative @p");
        }).waitTicks(20).run(mc -> {
            base[0] = Pops.started;
            base[1] = Pops.entityPops;
            base[2] = Pops.handedOff;
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            SelfTest.startCapture("bepop", 5 * 12 + 20);
        });
        for (int i = 0; i < items.length; i++) {
            String item = items[i];
            BlockPos against = new BlockPos(i * 2 - 4, Y - 1, 0);
            s.server(srv -> cmd(srv, "item replace entity @p weapon.mainhand with minecraft:" + item))
                .waitTicks(1)
                .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(against).add(0, 0.5, 0), Direction.UP, against, false)))
                .waitTicks(11);
        }
        s.waitTicks(20).check("bepop_paths", mc -> {
            SelfTest.stopCapture();
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            int started = Pops.started - base[0], entity = Pops.entityPops - base[1], handed = Pops.handedOff - base[2];
            SnappyBlocks.LOG.info("[selftest] bepop: {} pops, {} through the renderer, {} handed off", started, entity, handed);
            for (int i = 0; i < items.length; i++) {
                if (mc.level.getBlockState(new BlockPos(i * 2 - 4, Y, 0)).isAir()) return items[i] + " not placed";
            }
            if (entity != 2) return entity + " renderer pops (chest, banner expected)";
            if (started != 4) return started + " pops (4 expected: no pop for the enchanting table)";
            if (handed != 2) return handed + " hand-offs (furnace, barrel expected)";
            return Pops.active() == 0 && Hidden.isEmpty() ? null : "pops left";
        });
    }

    /** dev/server/mp.py: role "a" places a block at {@link #MP_SPOT}; role "b" must see it appear as a remote change. */
    static Script multiplayer(String role) {
        Script s = new Script();
        s.until("join", 2400, mc -> mc.player != null && mc.level != null && mc.gui.screen() == null).waitTicks(40)
            .check("joined_" + role, mc -> null)
            .run(mc -> SnappyBlocks.LOG.info("SB-MP {} ready", role))
            .until("platform", 2400, mc -> mc.level.getBlockState(MP_SPOT.below()).is(Blocks.STONE))
            .waitTicks(40);
        if (role.equals("a")) {
            s.run(mc -> say(mc, "item replace entity @s weapon.mainhand with minecraft:oak_planks 8"))
                .until("planks in hand", 200, mc -> mc.player.getMainHandItem().is(net.minecraft.world.item.Items.OAK_PLANKS))
                .run(mc -> {
                    Probe.placed = Probe.placedPredicted = 0;
                    BlockPos under = MP_SPOT.below();
                    mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(under).add(0, 0.5, 0), Direction.UP, under, false));
                })
                .until("server to keep the planks", 200, mc -> mc.level.getBlockState(MP_SPOT).is(Blocks.OAK_PLANKS))
                .check("mp_place_predicted", mc -> Probe.placedPredicted >= 1 ? null : "probe: " + Probe.summary())
                .waitTicks(200);
        } else {
            s.until("remote planks", 1200, mc -> mc.level.getBlockState(MP_SPOT).is(Blocks.OAK_PLANKS))
                .check("mp_remote_seen", mc -> Probe.placed >= 1 && Probe.placedPredicted == 0 && MP_SPOT.equals(Probe.lastPlaced) ? null
                    : "probe: " + Probe.summary() + " last " + Probe.lastPlaced)
                .check("mp_remote_pop", mc -> Pops.remote >= 1 ? null : "the remote placement didn't pop (" + Pops.started + " pops)");
        }
        // M1 stop/go: a break on a server bursts on both clients and its drop is claimed by the burst, also at 200 ms
        BlockPos dirt = new BlockPos(3, Y, -1);
        int[] base = new int[4];
        s.run(mc -> {
            base[0] = Bursts.started;
            base[1] = Bursts.claimed;
            base[2] = Bursts.watchdogs;
            base[3] = Pulses.started;
            Bursts.maxClaimDelay = 0;
        });
        if (role.equals("a")) {
            s.run(mc -> say(mc, "setblock 3 " + Y + " -1 minecraft:dirt")).until("dirt", 200, mc -> mc.level.getBlockState(dirt).is(Blocks.DIRT))
                .run(mc -> say(mc, "item replace entity @s weapon.mainhand with minecraft:air")).waitTicks(20)
                .run(mc -> {
                    aim(mc, dirt);
                    SelfTest.attack = true;
                }).until("dirt to break", 400, mc -> {
                    aim(mc, dirt);
                    if (!mc.level.getBlockState(dirt).isAir()) return false;
                    SelfTest.attack = false;
                    return true;
                });
        } else {
            s.until("remote dirt", 1200, mc -> mc.level.getBlockState(dirt).is(Blocks.DIRT))
                .until("remote dirt to break", 1200, mc -> mc.level.getBlockState(dirt).isAir());
        }
        s.waitTicks(40).check("mp_burst_" + role, mc -> {
            int started = Bursts.started - base[0], claimed = Bursts.claimed - base[1], dogs = Bursts.watchdogs - base[2];
            SnappyBlocks.LOG.info("SB-MP {} burst: {} bursts, {} claimed, {} watchdog, drop arrived {} ticks after the burst", role, started, claimed, dogs,
                String.format("%.1f", Bursts.maxClaimDelay));
            if (started != 1) return "bursts " + started + " of 1";
            if (claimed != 1) return "claimed " + claimed + " of 1 (drop arrived after the claim window?)";
            if (dogs > 0) return dogs + " drops shown by the watchdog";
            return null;
        }).check("mp_pulse_" + role, mc -> Pulses.started - base[3] >= 2 ? null : (Pulses.started - base[3]) + " pulses while the dirt was mined")
            .waitTicks(role.equals("a") ? 100 : 20);
        s.run(mc -> SnappyBlocks.LOG.info("SB-MP {} done: {}", role, Probe.summary()));
        return s;
    }
}
