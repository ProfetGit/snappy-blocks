package io.github.profetgit.snappyblocks.selftest;

import static io.github.profetgit.snappyblocks.selftest.Scenarios.Y;
import static io.github.profetgit.snappyblocks.selftest.Scenarios.cmd;

import io.github.profetgit.profetsettings.ProfetSettings;
import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.SnappyBlocks;
import io.github.profetgit.snappyblocks.burst.Bursts;
import io.github.profetgit.snappyblocks.burst.Dust;
import io.github.profetgit.snappyblocks.burst.Puff;
import io.github.profetgit.snappyblocks.item.Ghosts;
import io.github.profetgit.snappyblocks.item.ItemFx;
import io.github.profetgit.snappyblocks.pop.Hidden;
import io.github.profetgit.snappyblocks.pop.Pops;
import io.github.profetgit.snappyblocks.pop.ShaderPack;
import io.github.profetgit.snappyblocks.pulse.Pulses;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

// Scenes for player reports that need another mod or screen; only when named.
final class ReportScenes {
    static final List<String> NAMES = List.of("pausemenu", "sable", "sable_settings", "othermod", "blinkitems", "cutout", "plantplace", "plantsway", "dustview");

    private ReportScenes() {}

    static void add(Script s, String name) {
        switch (name) {
            case "pausemenu" -> pauseMenu(s);
            case "sable" -> sable(s);
            case "sable_settings" -> sableSettings(s);
            case "othermod" -> otherMod(s);
            case "cutout" -> cutout(s);
            case "plantplace" -> plantPlace(s);
            case "plantsway" -> plantSway(s);
            case "dustview" -> dustView(s);
            default -> blinkItems(s);
        }
    }

    // the settings opened from the Game Menu with the menu background blur at its strongest; frames to be looked at
    private static void pauseMenu(Script s) {
        for (int blur : new int[] {5, 10}) {
            s.run(mc -> {
//? if >=1.21 {
                mc.options.menuBackgroundBlurriness().set(blur);
//?}
                mc.gui.setScreen(new PauseScreen(true));
            }).waitTicks(20).run(mc -> SelfTest.startCapture("pausemenu-" + blur + "-a", 1)).waitTicks(3).run(mc -> {
                var golems = UiScenes.golems(mc);
                SelfTest.record("pausemenu_button_" + blur, golems.size() == 1, "golem buttons: " + golems.size());
                if (!golems.isEmpty()) UiInput.click(mc, golems.get(0).getX() + 10, golems.get(0).getY() + 10);
            }).waitTicks(40).check("pausemenu_hub_" + blur, mc -> ProfetSettings.isScreen(mc.gui.screen()) ? null : "screen " + mc.gui.screen())
                .run(mc -> SelfTest.startCapture("pausemenu-" + blur + "-b", 1)).waitTicks(3).run(mc -> mc.gui.setScreen(null)).waitTicks(5);
        }
    }

    // Sable: a turned plate of blocks as a sub-level; placing, mining and breaking animate on it
    private static void sable(Script s) {
        BlockPos[] at = new BlockPos[1];
        int[] base = new int[3];
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "gamemode creative @p");
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 22");
            cmd(srv, "fill -1 " + Y + " 0 1 " + Y + " 2 minecraft:cobblestone");
        }).waitTicks(20).server(srv -> cmd(srv, "sable assemble area -1 " + Y + " 0 1 " + Y + " 2"))
            .waitTicks(10).server(srv -> cmd(srv, "sable teleport @e 0.5 " + (Y + 0.3) + " 1.5 35 0"))
            .server(srv -> cmd(srv, "item replace entity @p weapon.mainhand with minecraft:gold_block 8")).waitTicks(80)
            .check("sable_aim", mc -> {
                if (!(mc.hitResult instanceof BlockHitResult h) || mc.level.getBlockState(h.getBlockPos()).isAir()) return "no block under the crosshair: " + mc.hitResult;
                BlockPos p = h.getBlockPos();
                SnappyBlocks.LOG.info("[selftest] sable: crosshair on {} {}", p, mc.level.getBlockState(p));
                return Math.abs(p.getX()) + Math.abs(p.getZ()) > 10000 ? null : "not a sub-level block: " + p;
            }).run(mc -> {
                BlockHitResult h = (BlockHitResult) mc.hitResult;
                at[0] = h.getBlockPos().relative(h.getDirection());
                base[0] = Pops.started;
                SelfTest.startCapture("sable-place", 24);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, h);
            }).waitTicks(2).check("sable_place_pops", mc -> {
                if (mc.level.getBlockState(at[0]).isAir()) return "nothing was placed at " + at[0];
                int pops = Pops.started - base[0];
                return pops == 1 ? null : pops + " pops";
            }).waitTicks(40).check("sable_place_handed_off", mc -> Hidden.isEmpty() ? null : "still hidden").run(mc -> {
                SelfTest.stopCapture();
                SelfTest.startCapture("sable-after", 1);
                base[1] = Pulses.started;
                base[2] = Bursts.started;
            }).waitTicks(3).run(mc -> {
                SelfTest.startCapture("sable-mine", 30);
                Pulses.hit(at[0], Direction.UP);
            }).waitTicks(3).run(mc -> Pulses.hit(at[0], Direction.UP)).waitTicks(3)
            .check("sable_mine_pulses", mc -> Pulses.started > base[1] ? null : "no pulse")
            .waitTicks(20).run(mc -> {
                SelfTest.stopCapture();
                SelfTest.startCapture("sable-break", 30);
                mc.gameMode.startDestroyBlock(at[0], Direction.UP);
            }).waitTicks(20)
            .check("sable_break_bursts", mc -> {
                SelfTest.stopCapture();
                if (!mc.level.getBlockState(at[0]).isAir()) return "the block did not break";
                return Bursts.started > base[2] && Hidden.isEmpty() ? null : (Bursts.started - base[2]) + " bursts, hidden empty " + Hidden.isEmpty();
            })
            // and on a sub-level in motion: pushed up, then placed on at the slowest speed
            .server(srv -> cmd(srv, "sable physics impulse @e linear 0 60 0 global")).waitTicks(2).run(mc -> {
                SelfTest.stopCapture();
                Config.get().popSpeed = 40;
                base[0] = Pops.started;
                SelfTest.startCapture("sable-moving", 30);
                if (mc.hitResult instanceof BlockHitResult h && !mc.level.getBlockState(h.getBlockPos()).isAir()) mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, h);
            }).waitTicks(1).check("sable_moving_pops", mc -> Pops.started > base[0] ? null : "no pop on the moving sub-level, aimed at " + mc.hitResult)
            .waitTicks(30).run(mc -> Config.get().popSpeed = 100);
        // the ordinary world next to it still animates
        s.run(mc -> base[0] = Pops.started).server(srv -> cmd(srv, "tp @p 8.5 " + Y + " -2.0 0 35")).waitTicks(20).run(mc -> {
            BlockPos floor = new BlockPos(8, Y - 1, 0);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
        }).waitTicks(2).check("sable_world_still_pops", mc -> Pops.started > base[0] ? null : "no pop in the ordinary world").waitTicks(30);
    }

    // Sable with the settings of report #57: pop off, mining off, twirl, shockwave, cubes. Nothing of ours may run on the sub-level; the ordinary world does
    private static void sableSettings(Script s) {
        BlockPos[] at = new BlockPos[1];
        int[] n = new int[8];
        Object[] saved = new Object[1];
        s.run(mc -> {
            Config c = Config.get();
            saved[0] = new Object[] {c.pop, c.pulse, c.breakStyle, c.placeEffect, c.cubes};
            c.pop = false;
            c.pulse = false;
            c.breakStyle = "twirl";
            c.placeEffect = "shockwave";
            c.cubes = true;
        }).server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "gamemode creative @p");
            cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 22");
            cmd(srv, "fill -1 " + Y + " 0 1 " + Y + " 2 minecraft:cobblestone");
        }).waitTicks(20).server(srv -> cmd(srv, "sable assemble area -1 " + Y + " 0 1 " + Y + " 2"))
            .server(srv -> cmd(srv, "item replace entity @p weapon.mainhand with minecraft:gold_block 8")).waitTicks(80)
            .check("sable2_aim", mc -> {
                if (!(mc.hitResult instanceof BlockHitResult h) || mc.level.getBlockState(h.getBlockPos()).isAir()) return "no block under the crosshair: " + mc.hitResult;
                BlockPos p = h.getBlockPos();
                return Math.abs(p.getX()) + Math.abs(p.getZ()) > 10000 ? null : "not a sub-level block: " + p;
            }).run(mc -> {
                BlockHitResult h = (BlockHitResult) mc.hitResult;
                at[0] = h.getBlockPos().relative(h.getDirection());
                n[0] = Pops.started;
                n[1] = Bursts.started;
                n[2] = Pulses.started;
                n[3] = Puff.puffs;
                n[4] = Puff.chipsMade + Dust.made + Dust.rings;
                SelfTest.startCapture("sable2-place", 30);
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, h);
            }).waitTicks(3).check("sable2_place_visible", mc -> {
                if (mc.level.getBlockState(at[0]).isAir()) return "nothing was placed at " + at[0];
                return Hidden.isEmpty() ? null : "a block is hidden after the place";
            }).waitTicks(40).check("sable2_place_nothing", mc -> {
                int pops = Pops.started - n[0], puffs = Puff.puffs - n[3], chips = Puff.chipsMade + Dust.made + Dust.rings - n[4];
                SnappyBlocks.LOG.info("[selftest] sable2 place: pops {} puffs {} chips {} hidden empty {}", pops, puffs, chips, Hidden.isEmpty());
                return pops == 0 && puffs == 0 && chips == 0 && Hidden.isEmpty() ? null : pops + " pops, " + puffs + " puffs, " + chips + " chips/dust, hidden empty " + Hidden.isEmpty();
            }).run(mc -> {
                SelfTest.stopCapture();
                Pulses.hit(at[0], Direction.NORTH);
                SelfTest.startCapture("sable2-break", 30);
                mc.gameMode.startDestroyBlock(at[0], Direction.UP);
            }).waitTicks(2).check("sable2_break_visible_or_gone", mc -> Hidden.isEmpty() ? null : "a block is hidden during the break")
            .waitTicks(30).check("sable2_break_nothing", mc -> {
                int bursts = Bursts.started - n[1], pulses = Pulses.started - n[2];
                SnappyBlocks.LOG.info("[selftest] sable2 break: bursts {} pulses {} hidden empty {}", bursts, pulses, Hidden.isEmpty());
                if (!mc.level.getBlockState(at[0]).isAir()) return "the block did not break";
                return bursts == 0 && pulses == 0 && Hidden.isEmpty() ? null : bursts + " bursts, " + pulses + " pulses, hidden empty " + Hidden.isEmpty();
            }).run(mc -> {
                SelfTest.stopCapture();
                n[5] = ItemFx.tracked;
                n[6] = Ghosts.dropped;
            }).server(srv -> cmd(srv, "setblock " + at[0].getX() + " " + at[0].getY() + " " + at[0].getZ() + " minecraft:dirt"))
            .waitTicks(10).run(mc -> SelfTest.startCapture("sable2-drop", 40))
            .server(srv -> cmd(srv, "setblock " + at[0].getX() + " " + at[0].getY() + " " + at[0].getZ() + " minecraft:air destroy"))
            .waitTicks(5).run(mc -> {
                int items = 0;
                for (var e : mc.level.entitiesForRendering()) {
                    if (e instanceof net.minecraft.world.entity.item.ItemEntity ie) {
                        items++;
                        SnappyBlocks.LOG.info("[selftest] sable2 drop: item at {} {} {}", ie.getX(), ie.getY(), ie.getZ());
                    }
                }
                SnappyBlocks.LOG.info("[selftest] sable2 drop: items {} tracked {} (+{}) ghosts {} hiddenNow {} bursts {}", items, ItemFx.tracked, ItemFx.tracked - n[5], Ghosts.active(), Ghosts.hiddenNow(), Bursts.started - n[1]);
            }).waitTicks(60).run(mc -> {
                SelfTest.stopCapture();
                SnappyBlocks.LOG.info("[selftest] sable2 drop end: landings {} ghosts {} hiddenNow {} hidden empty {}", ItemFx.landings, Ghosts.active(), Ghosts.hiddenNow(), Hidden.isEmpty());
            }).check("sable2_drop_nothing_hidden", mc -> Ghosts.hiddenNow() == 0 && Hidden.isEmpty() ? null : "hidden items " + Ghosts.hiddenNow() + ", hidden empty " + Hidden.isEmpty());
        // control: the ordinary world with the same settings
        s.server(srv -> cmd(srv, "tp @p 12.5 " + Y + " -2.0 0 35")).waitTicks(20).run(mc -> {
            n[0] = Pops.started;
            n[1] = Bursts.started;
            n[3] = Dust.rings;
            n[6] = Puff.puffs;
            n[7] = Dust.made;
            BlockPos floor = new BlockPos(12, Y - 1, 0);
            at[0] = floor.above();
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
        }).waitTicks(40).check("sable2_world_shockwave", mc -> Dust.rings > n[3] ? null : "state " + mc.level.getBlockState(at[0]) + " at " + at[0] + " clouds " + (Dust.made - n[7]) + " puffs " + (Puff.puffs - n[6]) + " pops " + (Pops.started - n[0]) + ": no shockwave ring in the ordinary world")
            .run(mc -> mc.gameMode.startDestroyBlock(at[0], Direction.UP)).waitTicks(10)
            .check("sable2_world_twirl", mc -> Bursts.started > n[1] ? null : "no twirl in the ordinary world").waitTicks(30).run(mc -> {
                Config c = Config.get();
                Object[] o = (Object[]) saved[0];
                c.pop = (Boolean) o[0];
                c.pulse = (Boolean) o[1];
                c.breakStyle = (String) o[2];
                c.placeEffect = (String) o[3];
                c.cubes = (Boolean) o[4];
            });
    }

    // blocks of another mod (var items: full ids joined by +): placed by hand and broken; a frame early in the pop and one after
    private static void otherMod(Script s) {
        String[] ids = System.getProperty("snappy_blocks.selftest.items", "").split("[+]");
        BlockPos floor = new BlockPos(0, Y - 1, 0), at = floor.above();
        int[] base = new int[2];
        for (int i = 0; i < ids.length; i++) {
            String id = ids[i], tag = "othermod-" + i;
            s.server(srv -> {
                Scenarios.clearArea(srv);
                cmd(srv, "gamemode creative @p");
                cmd(srv, "tp @p 0.5 " + Y + " -2.0 0 35");
                cmd(srv, "item replace entity @p weapon.mainhand with " + id + " 4");
            }).waitTicks(20).run(mc -> {
                base[0] = Pops.started;
                base[1] = Bursts.started;
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
                SelfTest.startCapture(tag + "-early", 6);
            }).waitTicks(30).run(mc -> {
                SelfTest.stopCapture();
                SelfTest.startCapture(tag + "-late", 1);
            }).waitTicks(3).check("othermod_place_" + i, mc -> {
                var state = mc.level.getBlockState(at);
                SnappyBlocks.LOG.info("[selftest] othermod {}: {} pops {} quads {} blockEntity {}", id, state, Pops.started - base[0], Pops.hasQuads(state), state.hasBlockEntity());
                if (state.isAir()) return id + " was not placed";
                return Hidden.isEmpty() ? null : id + " still hidden";
            }).server(srv -> cmd(srv, "setblock 0 " + Y + " 0 minecraft:air destroy")).waitTicks(4).run(mc -> SelfTest.startCapture(tag + "-broken", 1)).waitTicks(30)
                .run(mc -> SnappyBlocks.LOG.info("[selftest] othermod {}: bursts {}", id, Bursts.started - base[1]));
        }
    }

    // a see-through model on a block vanilla lists as solid (addon cutout): placed, mined and broken; frames to be looked at
    private static void cutout(Script s) {
        BlockPos floor = new BlockPos(0, Y - 1, 0), at = floor.above();
        int[] base = new int[3];
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "gamemode creative @p");
            cmd(srv, "tp @p 0.5 " + Y + " -1.6 0 35");
            cmd(srv, "item replace entity @p weapon.mainhand with minecraft:anvil");
        }).waitTicks(40).run(mc -> {
            base[0] = Pops.started;
            base[1] = Pulses.started;
            base[2] = Bursts.started;
            SelfTest.startCapture("cutout-place", 16);
            mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
        }).waitTicks(30).run(mc -> {
            SelfTest.stopCapture();
            SelfTest.startCapture("cutout-rest", 1);
        }).waitTicks(5).check("cutout_pop", mc -> Pops.started > base[0] && !mc.level.getBlockState(at).isAir() ? null : "no pop")
            .server(srv -> {
                cmd(srv, "gamemode survival @p");
                cmd(srv, "item replace entity @p weapon.mainhand with minecraft:netherite_pickaxe");
            }).waitTicks(20).run(mc -> {
                Scenarios.aim(mc, at);
                SelfTest.startCapture("cutout-mine", 90);
                SelfTest.attack = true;
            }).until("the anvil to break", 200, mc -> {
                Scenarios.aim(mc, at);
                if (!mc.level.getBlockState(at).isAir()) return false;
                SelfTest.attack = false;
                SelfTest.stopCapture();
                SelfTest.startCapture("cutout-break", 16);
                return true;
            }).waitTicks(30).check("cutout_pulse_burst", mc -> {
                SelfTest.stopCapture();
                int pulses = Pulses.started - base[1], bursts = Bursts.started - base[2];
                return pulses > 0 && bursts > 0 ? null : pulses + " pulses, " + bursts + " bursts";
            }).server(srv -> cmd(srv, "kill @e[type=!player]"));
    }

    // replaceable plants set on grass with the hand pop (two-tall ones as one); water, snow and a server setblock don't
    private static void plantPlace(Script s) {
//? if >=1.21 {
        String grass = "short_grass";
//?} else {
/*        String grass = "grass";
*///?}
        String[] plants = {grass, "fern", "tall_grass", "large_fern", "dead_bush", "poppy", "dandelion", "oak_sapling"};
        int[] base = new int[4];
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "fill -6 " + (Y - 1) + " -2 6 " + (Y - 1) + " 6 minecraft:grass_block");
            cmd(srv, "gamemode creative @p");
            cmd(srv, "tp @p 0.5 " + Y + " -2.6 0 28");
        }).waitTicks(40).run(mc -> {
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
            SnappyBlocks.LOG.info("[selftest] plantplace: shader pack active = {}", ShaderPack.active());
            base[3] = Pops.shadowDrawn;
            SelfTest.startCapture("plantplace", plants.length * 36 + 120);
        });
        for (int i = 0; i < plants.length; i++) {
            String id = plants[i];
            // the flowers and the sapling stand in front: the back row is as wide as the view
            BlockPos at = i < 5 ? new BlockPos(2 - i, Y, 0) : new BlockPos(6 - i, Y, -1);
            boolean two = id.startsWith("tall_") || id.startsWith("large_");
            s.server(srv -> cmd(srv, "item replace entity @p weapon.mainhand with minecraft:" + id + " 8")).waitTicks(4).run(mc -> {
                base[0] = Pops.started;
                use(mc, at.below());
                int pops = Pops.started - base[0];
                boolean whole = Pops.popping(at) && Pops.popping(at.above()) == two;
                SelfTest.record("plantplace_" + id, pops == (two ? 2 : 1) && whole, pops + " pops, " + mc.level.getBlockState(at));
            }).waitTicks(8);
        }
        s.waitTicks(40).run(mc -> {
            SelfTest.stopCapture();
            int shadows = Pops.shadowDrawn - base[3];
            SnappyBlocks.LOG.info("[selftest] plantplace: {} copies drawn into the shadow pass", shadows);
            if (Boolean.getBoolean("snappy_blocks.selftest.shadows")) SelfTest.record("plantplace_shadows", shadows > 0, shadows + " drawn");
            SelfTest.startCapture("plantplace-rest", 1);
        }).waitTicks(5).check("plantplace_settled", mc -> Pops.active() == 0 && Hidden.isEmpty() ? null : Pops.active() + " pops left");

        BlockPos server = new BlockPos(-4, Y, 0);
        s.run(mc -> base[0] = Pops.started).server(srv -> cmd(srv, "setblock -4 " + Y + " 0 minecraft:" + grass)).waitTicks(10)
            .check("plantplace_server_still", mc -> !mc.level.getBlockState(server).isAir() && Pops.started == base[0] ? null
                : (Pops.started - base[0]) + " pops, " + mc.level.getBlockState(server));
        BlockPos snow = new BlockPos(3, Y, 0);
        s.server(srv -> cmd(srv, "item replace entity @p weapon.mainhand with minecraft:snow 8")).waitTicks(4).run(mc -> {
            base[0] = Pops.started;
            use(mc, snow.below());
        }).waitTicks(10).check("plantplace_snow_still", mc -> !mc.level.getBlockState(snow).isAir() && Pops.started == base[0] ? null
            : (Pops.started - base[0]) + " pops, " + mc.level.getBlockState(snow));
        // a block set into grass, once at rest and once while the grass is still popping
        BlockPos rested = new BlockPos(2, Y, 0), fresh = new BlockPos(-3, Y, 0);
        s.server(srv -> {
            cmd(srv, "item replace entity @p weapon.mainhand with minecraft:stone 8");
        }).waitTicks(10).run(mc -> {
            base[0] = Pops.started;
            use(mc, rested);
        }).waitTicks(30).check("plantplace_into_grass", mc -> Pops.started - base[0] == 1 && mc.level.getBlockState(rested).canOcclude() ? null
            : (Pops.started - base[0]) + " pops, " + mc.level.getBlockState(rested))
            .server(srv -> cmd(srv, "item replace entity @p weapon.offhand with minecraft:" + grass + " 8")).waitTicks(4).run(mc -> {
                mc.gameMode.useItemOn(mc.player, InteractionHand.OFF_HAND, hit(fresh.below()));
                boolean still = Pops.popping(fresh);
                base[0] = Pops.started;
                use(mc, fresh);
                SelfTest.record("plantplace_into_popping_grass", still && Pops.started - base[0] == 1 && mc.level.getBlockState(fresh).canOcclude(),
                    "grass popping " + still + ", " + (Pops.started - base[0]) + " pops, " + mc.level.getBlockState(fresh));
            }).waitTicks(30).check("plantplace_into_grass_settled", mc -> Pops.active() == 0 && Hidden.isEmpty() ? null : Pops.active() + " pops left")
            .server(srv -> cmd(srv, "item replace entity @p weapon.offhand with minecraft:air"));

        // refused by the server (its world border excludes the spot, the client's doesn't)
        BlockPos at = new BlockPos(5, Y, 0);
        s.server(srv -> {
            cmd(srv, "worldborder center 0 0");
            cmd(srv, "worldborder set 8");
            cmd(srv, "tp @p 3.5 " + Y + " 0.5 -90 40");
            cmd(srv, "item replace entity @p weapon.mainhand with minecraft:tall_grass 8");
        }).waitTicks(20).run(mc -> {
            mc.level.getWorldBorder().setSize(5.9999968E7);
            base[1] = Pops.denied;
            base[2] = Pops.started;
            use(mc, at.below());
        }).waitTicks(30).check("plantplace_denied", mc -> {
            int denied = Pops.denied - base[1], pops = Pops.started - base[2];
            return pops == 2 && denied > 0 && mc.level.getBlockState(at).isAir() && mc.level.getBlockState(at.above()).isAir() && Pops.active() == 0 && Hidden.isEmpty() ? null
                : pops + " pops, " + denied + " denied, " + mc.level.getBlockState(at);
        }).server(srv -> cmd(srv, "worldborder set 59999968"));
        BlockPos water = new BlockPos(-5, Y, 4);
        s.server(srv -> {
            cmd(srv, "tp @p -4.5 " + Y + " 2.2 0 50");
            cmd(srv, "item replace entity @p weapon.mainhand with minecraft:water_bucket");
        }).waitTicks(10).run(mc -> {
            base[0] = Pops.started;
            Scenarios.aim(mc, water.below());
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }).waitTicks(10).check("plantplace_water_still", mc -> !mc.level.getFluidState(water).isEmpty() && Pops.started == base[0] ? null
            : (Pops.started - base[0]) + " pops, " + mc.level.getBlockState(water)).server(srv -> cmd(srv, "setblock -5 " + Y + " 4 minecraft:air")).run(mc -> {
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        });
    }

    // one plant at a time, its copy held at full size for most of a second before the hand-off: under a shader pack the
    // frames show whether the copy sways and is lit like the chunk mesh that takes over
    private static void plantSway(Script s) {
//? if >=1.21 {
        String grass = "short_grass";
//?} else {
/*        String grass = "grass";
*///?}
        String[] keys = {"pop.start", "pop.peak", "pop.ticks"}, values = {"1", "1", "18"};
        String[] before = new String[keys.length];
        int[] base = new int[1];
        s.run(mc -> {
            for (int i = 0; i < keys.length; i++) before[i] = System.setProperty("snappy_blocks.tune." + keys[i], values[i]);
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        });
        for (String id : new String[] {grass, "fern", "tall_grass", "poppy", "dandelion", "oak_sapling", "wheat_seeds", "sugar_cane", "twisting_vines"}) {
            BlockPos at = new BlockPos(0, Y, 0);
            s.server(srv -> {
                Scenarios.clearArea(srv);
                cmd(srv, "fill -6 " + (Y - 1) + " -2 6 " + (Y - 1) + " 6 minecraft:grass_block");
                cmd(srv, "gamemode creative @p");
                cmd(srv, "tp @p 0.5 " + Y + " -1.7 0 32");
                if (id.equals("wheat_seeds")) cmd(srv, "setblock 0 " + (Y - 1) + " 0 minecraft:farmland[moisture=7]");
                if (id.equals("wheat_seeds") || id.equals("sugar_cane")) cmd(srv, "setblock 1 " + (Y - 1) + " 0 minecraft:water");
                cmd(srv, "item replace entity @p weapon.mainhand with minecraft:" + id + " 8");
            }).waitTicks(40).run(mc -> SelfTest.startCapture("plantsway-" + id, 150)).waitTicks(4).run(mc -> {
                base[0] = Pops.handedOff;
                use(mc, at.below());
            }).waitTicks(50).check("plantsway_" + id, mc -> {
                SelfTest.stopCapture();
                return Pops.handedOff > base[0] && Pops.active() == 0 && Hidden.isEmpty() ? null : Pops.active() + " pops left";
            });
        }
        s.run(mc -> {
            for (int i = 0; i < keys.length; i++) {
                if (before[i] == null) System.clearProperty("snappy_blocks.tune." + keys[i]);
                else System.setProperty("snappy_blocks.tune." + keys[i], before[i]);
            }
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        });
    }

    // GitHub issue 70: the placing dust drawn with another view than the block (before 1.21.2 it is drawn late in the frame, with whatever
    // the game's matrices hold then). The player's settings; once plain, once with a 2 block shift left behind after the copies (Dust.testLeak)
    private static void dustView(Script s) {
        int[] base = new int[2];
        Object[] saved = new Object[1];
        BlockPos at = new BlockPos(0, Y, 0);
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "fill -6 " + (Y - 1) + " -4 6 " + (Y - 1) + " 6 minecraft:smooth_stone");
            cmd(srv, "fill 0 " + Y + " -2 0 " + (Y + 1) + " -2 minecraft:stone");
            cmd(srv, "gamemode survival @p");
            cmd(srv, "clear @p");
            cmd(srv, "item replace entity @p hotbar.0 with minecraft:oak_planks 32");
            cmd(srv, "tp @p 0.5 " + (Y + 2) + " -1.5 0 57");
        }).waitTicks(40).run(mc -> {
            Config c = Config.get();
            saved[0] = new Object[] {c.calm, c.placeEffect, c.placeStrength, c.cubes, c.enabled, c.chips};
            c.calm = true;
            c.placeEffect = "shockwave";
            c.placeStrength = 55;
            c.cubes = true;
            c.enabled = c.chips = true;
            TestCompat.selectSlot(mc.player, 0);
            if (!TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        });
        for (boolean leak : new boolean[] {false, true}) {
            String name = leak ? "on" : "off";
            s.run(mc -> {
                Dust.testLeak = leak;
                Dust.apartMax = 0;
                Dust.measured = 0;
                base[0] = Dust.rings;
                base[1] = Dust.drawn;
                Scenarios.aim(mc, at);
                SelfTest.startCapture("dustview-" + name, 56);
            }).waitTicks(2).run(mc -> use(mc, at.below())).waitTicks(16).check("dustview_" + name, mc -> {
                SelfTest.stopCapture();
                Dust.testLeak = false;
                SnappyBlocks.LOG.info("[selftest] dustview {}: {} rings, {} quads drawn, dust view {} blocks from the copies' view at the worst over {} frames",
                    name, Dust.rings - base[0], Dust.drawn - base[1], Dust.apartMax, Dust.measured);
                if (Dust.rings == base[0]) return "no ring";
                if (Dust.drawn == base[1]) return "no cloud drawn";
                return apartFail();
            }).server(srv -> cmd(srv, "setblock 0 " + Y + " 0 minecraft:air")).waitTicks(12);
        }
        s.run(mc -> {
            Object[] v = (Object[]) saved[0];
            Config c = Config.get();
            c.calm = (boolean) v[0];
            c.placeEffect = (String) v[1];
            c.placeStrength = (int) v[2];
            c.cubes = (boolean) v[3];
            c.enabled = (boolean) v[4];
            c.chips = (boolean) v[5];
            if (TestCompat.hudHidden(mc)) TestCompat.toggleHud(mc);
        }).server(srv -> cmd(srv, "fill 0 " + Y + " -2 0 " + (Y + 1) + " -2 minecraft:air"));
    }

    private static String apartFail() {
//? if >=1.21.2 {
        return null;
//?} else {
        /*if (Dust.measured == 0) return "the dust's view was never measured";
        return Dust.apartMax < 0.05 ? null : String.format("dust drawn %.2f blocks from the block", Dust.apartMax);
*///?}
    }

    private static void use(Minecraft mc, BlockPos on) {
        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit(on));
    }

    private static BlockHitResult hit(BlockPos on) {
        return new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false);
    }

    // items about to despawn beside things that draw after them, long enough for a mod that blinks them to skip many frames
    private static void blinkItems(Script s) {
        s.server(srv -> {
            Scenarios.clearArea(srv);
            cmd(srv, "tp @p 0.5 " + Y + " -3.0 0 25");
            cmd(srv, "setblock 2 " + Y + " 2 minecraft:chest");
            cmd(srv, "summon armor_stand -1.5 " + Y + " 2.0");
        }).waitTicks(20).server(srv -> {
            for (int i = 0; i < 6; i++) cmd(srv, Scenarios.item(-1.0 + i * 0.4, Y + 1.5, 1.0, "apple", 1, ",Age:5800"));
        }).run(mc -> {
            try {
                Object on = Class.forName("com.unascribed.fabrication.FabConf").getMethod("isEnabled", String.class).invoke(null, "*.despawning_items_blink");
                SnappyBlocks.LOG.info("[selftest] blinkitems: Forgery despawn blinking on = {}", on);
            } catch (ReflectiveOperationException absent) {
                SnappyBlocks.LOG.info("[selftest] blinkitems: no Forgery");
            }
            SelfTest.startCapture("blinkitems", 60);
        }).waitTicks(160).check("blinkitems_alive", mc -> {
            SelfTest.stopCapture();
            return null;
        }).server(srv -> cmd(srv, "kill @e[type=!player]"));
    }
}
