package io.github.profetgit.snappyblocks.selftest;

import static io.github.profetgit.snappyblocks.selftest.Scenarios.Y;
import static io.github.profetgit.snappyblocks.selftest.Scenarios.cmd;

import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.SnappyBlocks;
import io.github.profetgit.snappyblocks.burst.Bursts;
import io.github.profetgit.snappyblocks.burst.Chip;
import io.github.profetgit.snappyblocks.burst.Cubes;
import io.github.profetgit.snappyblocks.burst.Dust;
import io.github.profetgit.snappyblocks.burst.DustArt;
import io.github.profetgit.snappyblocks.burst.Puff;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Scene `particles`: the placing effects (off: none; bits once per block and per door or bed), chips bouncing by material,
 * 3D cubes (the mod's chips and vanilla's crumbs, only when on). Frames in out/frames/place, cubes and flat.
 */
final class ParticleScenes {
    private ParticleScenes() {}

    private static void place(Minecraft mc, BlockPos on) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false));
    }

    /** How many particles the game's particle system holds (newer versions list them by group: "SQ 3 T 0"). */
    private static int particles(Minecraft mc) {
        int sum = 0;
        for (String word : mc.particleEngine.countParticles().split("[^0-9]+")) if (!word.isEmpty()) sum += Integer.parseInt(word);
        return sum;
    }

    static void add(Script s) {
        int[] base = new int[4];
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "fill -6 " + (Y - 1) + " -4 6 " + (Y - 1) + " 6 minecraft:smooth_stone");
            cmd(srv, "tp @p 0.5 " + Y + " -2.6 0 36");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
            cmd(srv, "item replace entity @p hotbar.0 with minecraft:oak_planks 16");
            cmd(srv, "item replace entity @p hotbar.1 with minecraft:oak_door 4");
            cmd(srv, "item replace entity @p hotbar.2 with minecraft:red_bed 1");
        }).waitTicks(20).run(mc -> {
            Config c = Config.get();
            c.cubes = false;
            c.placeEffect = "off";
            c.placeStrength = 100;
            c.enabled = c.chips = c.burst = c.pop = true;
            TestCompat.selectSlot(mc.player, 0);
            base[0] = Puff.puffs;
        }).waitTicks(4).run(mc -> place(mc, new BlockPos(-2, Y - 1, 0))).waitTicks(16)
            .check("place_off", mc -> Puff.puffs == base[0] ? null : "a puff with placing particles off")
            .run(mc -> {
                Config.get().placeEffect = "bits";
                base[0] = Puff.puffs;
                base[1] = Puff.chipsMade;
                if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
                SelfTest.startCapture("place", 150);
            }).waitTicks(4).run(mc -> place(mc, new BlockPos(0, Y - 1, 0))).waitTicks(20)
            .check("place_on", mc -> Puff.puffs == base[0] + 1 && Puff.chipsMade > base[1] ? null
                : "puffs " + (Puff.puffs - base[0]) + ", chips " + (Puff.chipsMade - base[1]))
            .run(mc -> TestCompat.selectSlot(mc.player, 1)).waitTicks(4).run(mc -> place(mc, new BlockPos(1, Y - 1, 0))).waitTicks(20)
            .check("place_door", mc -> Puff.puffs == base[0] + 2 ? null : "puffs after a door: " + (Puff.puffs - base[0] - 1))
            .run(mc -> TestCompat.selectSlot(mc.player, 2)).waitTicks(4).run(mc -> place(mc, new BlockPos(-1, Y - 1, 0))).waitTicks(20)
            .check("place_bed", mc -> Puff.puffs == base[0] + 3 ? null : "puffs after a bed: " + (Puff.puffs - base[0] - 2))
            .run(mc -> {
                SelfTest.stopCapture();
                Config c = Config.get();
                c.pop = false;
                TestCompat.selectSlot(mc.player, 0);
                base[0] = Puff.puffs;
            }).waitTicks(4).run(mc -> place(mc, new BlockPos(2, Y - 1, 0))).waitTicks(12)
            .check("place_without_pop", mc -> Puff.puffs == base[0] + 1 ? null : "no puff with the pop off")
            .run(mc -> {
                Config c = Config.get();
                c.pop = true;
                c.placeEffect = "off";
            });

        // the dust effects and the explosion, each with only its own pieces, and nothing when off
        for (String effect : new String[] {"off", "poof", "shockwave", "explosion"}) {
            s.server(srv -> {
                Scenarios.clearArea(srv);
                cmd(srv, "item replace entity @p hotbar.3 with minecraft:sandstone 16");
                cmd(srv, "item replace entity @p hotbar.4 with minecraft:deepslate 16");
            }).waitTicks(20).run(mc -> {
                Config.get().placeEffect = effect;
                TestCompat.selectSlot(mc.player, 3);
                base[0] = Dust.made;
                base[1] = Puff.chipsMade;
                base[2] = Dust.rings;
                if (!effect.equals("off")) SelfTest.startCapture(effect, 90);
            }).waitTicks(4).run(mc -> place(mc, new BlockPos(0, Y - 1, 0))).waitTicks(18)
                .run(mc -> TestCompat.selectSlot(mc.player, 4)).waitTicks(4).run(mc -> place(mc, new BlockPos(-2, Y - 1, 0))).waitTicks(24)
                .check("effect_" + effect, mc -> {
                    SelfTest.stopCapture();
                    Config.get().placeEffect = "off";
                    int clouds = Dust.made - base[0], rings = Dust.rings - base[2], chips = Puff.chipsMade - base[1];
                    SnappyBlocks.LOG.info("[selftest] particles: {}: {} chips, {} clouds, {} rings for two blocks", effect, chips, clouds, rings);
                    if (effect.equals("explosion")) return chips >= 24 && clouds == 0 ? null : chips + " chips, " + clouds + " clouds";
                    if (chips != 0) return chips + " chips";
                    if (effect.equals("off")) return clouds == 0 ? null : clouds + " clouds with the effect off";
                    if (rings != (effect.equals("shockwave") ? 2 : 0)) return rings + " rings";
                    return clouds >= 12 ? null : clouds + " clouds for two blocks";
                });
        }

        // fast building: the next block lands where the last one's dust takes its light from, and no cloud may turn black
        for (String effect : new String[] {"poof", "shockwave"}) {
            s.server(srv -> {
                Scenarios.clearArea(srv);
                cmd(srv, "item replace entity @p hotbar.3 with minecraft:sandstone 16");
            }).waitTicks(20).run(mc -> {
                Config.get().placeEffect = effect;
                TestCompat.selectSlot(mc.player, 3);
                base[0] = Dust.dim;
                base[1] = Dust.made;
                base[2] = Dust.drawn;
                SelfTest.startCapture("stack-" + effect, 60);
            });
            for (int i = 0; i < 3; i++) {
                int y = Y - 1 + i;
                s.waitTicks(4).run(mc -> place(mc, new BlockPos(0, y, 0)));
            }
            s.waitTicks(24).check("stack_" + effect, mc -> {
                SelfTest.stopCapture();
                Config.get().placeEffect = "off";
                int dim = Dust.dim - base[0], clouds = Dust.made - base[1], quads = Dust.drawn - base[2];
                SnappyBlocks.LOG.info("[selftest] particles: stacked {}: {} clouds, {} drawn, {} of them unlit, {} left", effect, clouds, quads, dim, Dust.active());
                if (clouds < 8) return "only " + clouds + " clouds";
                if (quads < clouds * 3) return "the clouds were drawn only " + quads + " times";
                if (Dust.active() > 0) return Dust.active() + " clouds never ended";
                return dim == 0 ? null : "clouds drawn black " + dim + " times";
            });
        }

        // a wall built as fast as the hand allows, close up: dust born among blocks that are already there is lit too
        for (String effect : new String[] {"poof", "shockwave"}) {
            s.server(srv -> {
                Scenarios.clearArea(srv);
                cmd(srv, "item replace entity @p hotbar.3 with minecraft:sandstone 32");
            }).waitTicks(20).run(mc -> {
                Config.get().placeEffect = effect;
                TestCompat.selectSlot(mc.player, 3);
                base[0] = Dust.dim;
                base[1] = Dust.made;
                SelfTest.startCapture("wall-" + effect, 70);
            });
            for (int[] at : new int[][] {{-1, 0, 1}, {1, 0, 1}, {0, 0, 1}, {-1, 1, 1}, {1, 1, 1}, {0, 1, 1}, {0, 0, 0}, {-1, 0, 0}, {1, 0, 0}}) {
                int x = at[0], y = Y - 1 + at[1], z = at[2];
                s.waitTicks(1).run(mc -> place(mc, new BlockPos(x, y, z)));
            }
            s.waitTicks(24).check("wall_" + effect, mc -> {
                SelfTest.stopCapture();
                Config.get().placeEffect = "off";
                int dim = Dust.dim - base[0], clouds = Dust.made - base[1];
                SnappyBlocks.LOG.info("[selftest] particles: wall {}: {} clouds, drawn unlit {} times", effect, clouds, dim);
                if (clouds < 8) return "only " + clouds + " clouds";
                return dim == 0 ? null : "clouds drawn black " + dim + " times";
            });
        }

        // the dust is the mod's own: placing with it gives the game's particle system nothing it could move or drop
        for (String effect : new String[] {"off", "shockwave"}) {
            s.server(srv -> {
                Scenarios.clearArea(srv);
                cmd(srv, "fill -3 " + (Y + 1) + " 1 -1 " + (Y + 1) + " 1 minecraft:oak_planks");
                cmd(srv, "item replace entity @p hotbar.3 with minecraft:oak_planks 16");
                cmd(srv, "tp @p 1.8 " + Y + " -1.6 32 8");
            }).waitTicks(40).run(mc -> {
                Config c = Config.get();
                c.placeEffect = effect;
                c.chips = false;
                TestCompat.selectSlot(mc.player, 3);
                base[0] = Dust.drawn;
                base[3] = particles(mc);
                if (!effect.equals("off")) SelfTest.startCapture("side", 60);
            }).waitTicks(2).run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(new Vec3(0, Y + 1.5, 1.5), Direction.EAST, new BlockPos(-1, Y + 1, 1), false)))
                .waitTicks(5).check("own_" + effect, mc -> {
                    int quads = Dust.drawn - base[0], extra = particles(mc) - base[3];
                    SnappyBlocks.LOG.info("[selftest] particles: side placement, {}: {} dust quads, {} more game particles", effect, quads, extra);
                    if (mc.level.getBlockState(new BlockPos(0, Y + 1, 1)).isAir()) return "not placed against the side";
                    if (extra > 0) return extra + " game particles for a placement";
                    return (quads > 0) == !effect.equals("off") ? null : quads + " dust quads";
                }).waitTicks(20).run(mc -> {
                    SelfTest.stopCapture();
                    Config c = Config.get();
                    c.placeEffect = "off";
                    c.chips = true;
                });
        }
        s.server(srv -> cmd(srv, "tp @p 0.5 " + Y + " -2.6 0 36")).waitTicks(10);

        // frames only: dust over water and in front of glass must be layered like anything else see-through
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "fill -3 " + (Y - 1) + " 1 3 " + (Y - 1) + " 4 minecraft:water");
            cmd(srv, "fill -3 " + (Y - 2) + " 1 3 " + (Y - 2) + " 4 minecraft:sand");
            cmd(srv, "fill -3 " + Y + " 3 3 " + (Y + 1) + " 3 minecraft:light_blue_stained_glass");
            cmd(srv, "item replace entity @p hotbar.3 with minecraft:sandstone 16");
        }).waitTicks(60).run(mc -> {
            Config.get().placeEffect = "shockwave";
            TestCompat.selectSlot(mc.player, 3);
            base[0] = Dust.drawn;
            SelfTest.startCapture("wet", 60);
        }).waitTicks(4).run(mc -> place(mc, new BlockPos(0, Y - 1, 0))).waitTicks(24).check("over_water", mc -> {
            SelfTest.stopCapture();
            Config.get().placeEffect = "off";
            return Dust.drawn > base[0] ? null : "no dust drawn beside water";
        }).server(srv -> {
            cmd(srv, "fill -3 " + (Y - 1) + " 1 3 " + (Y - 1) + " 4 minecraft:smooth_stone");
            Scenarios.clearArea(srv);
        }).waitTicks(10);

        // the strength slider: more pieces, more clouds
        s.run(mc -> {
            Config c = Config.get();
            c.placeStrength = 25;
            int few = Puff.blastCount(), puffsFew = Dust.count(Dust.Style.POOF);
            double ringFew = Dust.half(DustArt.Sheet.RING), frontFew = Dust.radius(1);
            c.placeStrength = 200;
            int many = Puff.blastCount(), puffsMany = Dust.count(Dust.Style.POOF);
            double ringMany = Dust.half(DustArt.Sheet.RING), frontMany = Dust.radius(1);
            c.placeStrength = 100;
            double ring = Dust.half(DustArt.Sheet.RING);
            SelfTest.record("ring_strength", ringFew < ring * 0.6 && ringMany > ring && ringMany <= ring * 1.3
                && Math.abs(frontFew / ringFew - frontMany / ringMany) < 1e-6, ringFew + "/" + ring + "/" + ringMany);
            SnappyBlocks.LOG.info("[selftest] particles: strength 25/200: explosion {}/{}, poofs {}/{}", few, many, puffsFew, puffsMany);
            SelfTest.record("effect_strength", few > 0 && many >= few * 6 && puffsMany >= puffsFew * 6, few + "/" + many + " " + puffsFew + "/" + puffsMany);
        });

        for (String[] block : new String[][] {{"glass", "yes"}, {"sand", "no"}}) {
            s.server(srv -> {
                Scenarios.clearArea(srv);
                cmd(srv, "setblock 0 " + Y + " 0 minecraft:" + block[0]);
            }).waitTicks(30).run(mc -> {
                base[0] = Chip.bounced;
                base[1] = Bursts.chipsMade;
            }).server(srv -> cmd(srv, "setblock 0 " + Y + " 0 minecraft:air destroy")).waitTicks(50).check("bounce_" + block[0], mc -> {
                int hops = Chip.bounced - base[0], chips = Bursts.chipsMade - base[1];
                SnappyBlocks.LOG.info("[selftest] particles: {} chips of {} bounced {} times", chips, block[0], hops);
                if (chips <= 0) return "no chips";
                return (hops > 0) == block[1].equals("yes") ? null : hops + " bounces";
            });
        }

        String[] blocks = {"stone", "oak_log", "grass_block", "glass", "diamond_ore"};
        for (String look : new String[] {"flat", "cubes"}) {
            boolean cubes = look.equals("cubes");
            s.server(srv -> {
                Scenarios.clearArea(srv);
                for (int i = 0; i < blocks.length; i++) cmd(srv, "setblock " + (i - 2) + " " + Y + " 0 minecraft:" + blocks[i]);
            }).waitTicks(30).run(mc -> {
                Config.get().cubes = cubes;
                base[0] = Cubes.drawn;
                SelfTest.startCapture(look, 200);
            });
            for (int i = 0; i < blocks.length; i++) {
                int x = i - 2;
                s.server(srv -> cmd(srv, "setblock " + x + " " + Y + " 0 minecraft:air destroy")).waitTicks(7);
            }
            s.waitTicks(30).check("cubes_" + (cubes ? "on" : "off"), mc -> {
                SelfTest.stopCapture();
                int drawn = Cubes.drawn - base[0];
                SnappyBlocks.LOG.info("[selftest] particles: {} cubes drawn ({})", drawn, look);
                return (drawn > 0) == cubes ? null : drawn + " cubes drawn with 3D " + (cubes ? "on" : "off");
            });
        }

        // a two-high tunnel: chips that fly into the roof come back down
        for (String look : new String[] {"flat", "cubes"}) {
            s.server(srv -> {
                Scenarios.clearArea(srv);
                cmd(srv, "fill -3 " + (Y + 2) + " -4 3 " + (Y + 2) + " 2 minecraft:smooth_stone");
                cmd(srv, "fill -1 " + (Y + 1) + " 0 1 " + (Y + 1) + " 0 minecraft:stone");
                cmd(srv, "tp @p 0.5 " + Y + " -2.6 0 0");
            }).waitTicks(30).run(mc -> {
                Config.get().cubes = look.equals("cubes");
                base[0] = Chip.roofed;
                base[1] = Chip.hung;
                base[2] = Bursts.chipsMade;
                SelfTest.startCapture("roof-" + look, 120);
            });
            for (int x = -1; x <= 1; x++) {
                int at = x;
                s.server(srv -> cmd(srv, "setblock " + at + " " + (Y + 1) + " 0 minecraft:air destroy")).waitTicks(7);
            }
            s.waitTicks(40).check("roof_" + look, mc -> {
                SelfTest.stopCapture();
                int roofed = Chip.roofed - base[0], hung = Chip.hung - base[1], chips = Bursts.chipsMade - base[2];
                SnappyBlocks.LOG.info("[selftest] particles: tunnel ({}): {} chips, {} met the roof, {} hung there", look, chips, roofed, hung);
                if (roofed == 0) return "no chip met the roof";
                return hung == 0 ? null : hung + " of " + chips + " chips hung from the roof";
            });
        }
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "fill -3 " + (Y + 2) + " -4 3 " + (Y + 2) + " 2 minecraft:air");
            cmd(srv, "tp @p 0.5 " + Y + " -2.6 0 36");
        }).waitTicks(10);

        // the worst case: 60 blocks at once, vanilla's 3,800 crumbs and a burst's chips, all cubes
        long[] cost = new long[1];
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "fill -2 " + Y + " 0 2 " + (Y + 2) + " 3 minecraft:stone");
        }).waitTicks(30).run(mc -> {
            Config.get().cubes = true;
            base[0] = Cubes.drawn;
            cost[0] = Cubes.spentNanos;
        }).server(srv -> cmd(srv, "fill -2 " + Y + " 0 2 " + (Y + 2) + " 3 minecraft:air destroy")).waitTicks(30).check("cubes_mass", mc -> {
            int drawn = Cubes.drawn - base[0];
            long ns = Cubes.spentNanos - cost[0];
            SnappyBlocks.LOG.info("[selftest] particles: 60-block break, {} cube draws, {} ns each", drawn, drawn == 0 ? 0 : ns / drawn);
            return drawn > 0 ? null : "no cubes";
        });

        // vanilla's own crumbs are cubes too: Snappy chips off, so every particle here is vanilla's
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "setblock 0 " + Y + " 0 minecraft:stone");
        }).waitTicks(30).run(mc -> {
            Config.get().chips = false;
            base[0] = Cubes.drawn;
            base[1] = Chip.shrunk;
            SelfTest.startCapture("crumbs", 150);
        }).server(srv -> cmd(srv, "setblock 0 " + Y + " 0 minecraft:air destroy")).waitTicks(10).check("cubes_vanilla", mc -> {
            int drawn = Cubes.drawn - base[0];
            return drawn > 0 ? null : "vanilla crumbs stayed flat";
        }).waitTicks(45).check("crumbs_shrink", mc -> {
            SelfTest.stopCapture();
            int shrunk = Chip.shrunk - base[1];
            Config c = Config.get();
            c.chips = true;
            c.cubes = false;
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            return shrunk > 0 ? null : "vanilla crumbs never shrank";
        });
    }
}
