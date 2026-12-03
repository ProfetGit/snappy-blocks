package io.github.profetgit.snappyblocks.pop;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.Tune;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.joml.Quaternionf;

/**
 * The placing animations (config `popStyle`; `pop` is the master switch) as curves. Pop is {@link Pops#scale}; the
 * others move the copy first (Twirl: rises and spins once; Drop: falls from just off its support and wobbles) and then
 * settle with a jelly squash. All of them end exactly on the block.
 * Times are ticks from the placement; `popSpeed` applies. Calm mode keeps Pop.
 */
public final class Place {
    public enum Style { POP, TWIRL, DROP }

    /** The config file's names, in the order of {@link Style}. */
    public static final String[] STYLES = {"pop", "twirl", "drop"};

    static final String SPIN = Tune.def("place.twirl.spin", 5.5), SPIN_SETTLE = Tune.def("place.twirl.settle", 3.5);
    static final String TURN = Tune.def("place.twirl.turn", 270), LIFT = Tune.def("place.twirl.lift", 0.45);
    static final String FALL = Tune.def("place.drop.fall", 3), FALL_SETTLE = Tune.def("place.drop.settle", 5.5);
    static final String HEIGHT = Tune.def("place.drop.height", 0.6), WOBBLE = Tune.def("place.drop.wobble", 14);
    static final String JELLY = Tune.def("place.jelly", 0.18);

    private Place() {}

    /** The chosen animation; POP while the effect is off and in Calm mode. */
    public static Style style() {
        Config c = Config.get();
        int i = c.pop && !c.calm ? java.util.Arrays.asList(STYLES).indexOf(c.popStyle) : -1;
        return i < 0 ? Style.POP : Style.values()[i];
    }

    /** Ticks until the block is where it belongs and the settling starts. */
    public static double travel(Style style) {
        return switch (style) {
            case POP -> Math.max(0.05, Tune.get(Tune.POP_PEAK_AT)) * Pops.popTicks();
            case TWIRL -> Math.max(1, Tune.get(SPIN)) / Pops.speed();
            case DROP -> Math.max(1, Tune.get(FALL)) / Pops.speed();
        };
    }

    /** Ticks the whole animation lasts. */
    public static double ticks(Style style) {
        return switch (style) {
            case POP -> Pops.popTicks();
            case TWIRL -> travel(style) + Math.max(1, Tune.get(SPIN_SETTLE)) / Pops.speed();
            case DROP -> travel(style) + Math.max(1, Tune.get(FALL_SETTLE)) / Pops.speed();
        };
    }

    /** Picks the animation for a new pop, and fits it to what stands round the spot. */
    static void fit(Pops.Pop p, Style style, ClientLevel level, Player player, Direction support) {
        BlockState s = p.state;
        // a bed's halves lie side by side and would swing apart: it keeps the pop
        if (style == Style.POP || player == null || s.hasProperty(BlockStateProperties.BED_PART)) return;
        int height = 1;
        if (s.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
            // both halves move as one, about the lower one's cell
            height = 2;
            p.anchor = s.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? -1 : 0;
            support = Direction.DOWN;
        }
        BlockPos base = p.pos.above(p.anchor);
        // built sideways off another block but with ground under it: it moves as if set on that ground
        if (support.getAxis().isHorizontal() && !open(level, base, 1, Direction.DOWN)) support = Direction.DOWN;
        Direction facing = player.getDirection(), right = facing.getClockWise();
        p.support = support;
        p.side = right;
        for (Direction d : Direction.Plane.HORIZONTAL) p.tight |= level.getBlockState(base.relative(d)).canOcclude();
        if (style == Style.DROP) {
            // the wobble rocks left and right as the player sees it, or front to back where the sides are taken
            if (!open(level, base, height, right) || !open(level, base, height, right.getOpposite())) {
                if (open(level, base, height, facing) && open(level, base, height, facing.getOpposite())) p.side = facing;
                else p.blocked = true;
            }
        }
        p.style = style;
    }

    private static boolean open(ClientLevel level, BlockPos base, int height, Direction d) {
        for (int h = 0; h < height; h++) {
            BlockPos n = base.above(h).relative(d);
            if (!level.getBlockState(n).getCollisionShape(level, n).isEmpty()) return false;
        }
        return true;
    }

    /** Moves the pose (at the block's corner) to where the animation has the block {@code t} ticks after placing. */
    static void apply(PoseStack ps, Pops.Pop p, double t) {
        move(ps, p.style, p.support, p.side, p.tight, p.blocked, p.anchor, t);
    }

    /** The same for any block (the settings preview): what it stands on, the side a wobble leans to, its surroundings. */
    public static void move(PoseStack ps, Style style, Direction support, Direction side, boolean tight, boolean blocked, int anchor, double t) {
        double travel = travel(style), end = ticks(style);
        if (t >= end) return;
        t = Math.max(0, t);
        double amp = Math.min(1.3, Config.get().amplitude());
        ps.translate(0, anchor, 0);
        if (t < travel) {
            double u = t / travel;
            switch (style) {
                case TWIRL -> twirl(ps, support, tight, u, amp);
                case DROP -> fall(ps, support, side, blocked, u, amp);
                default -> {
                }
            }
        } else {
            double v = (t - travel) / (end - travel);
            double jelly = -Tune.get(JELLY) * amp * Math.sin(3 * Math.PI * v) * Math.pow(1 - v, 1.5);
            switch (style) {
                case TWIRL -> squash(ps, support, jelly);
                case DROP -> {
                    if (support == Direction.DOWN) {
                        double wobble = Math.toRadians(Tune.get(WOBBLE)) * amp * Math.sin(4 * Math.PI * v) * (1 - v) * (1 - v);
                        rock(ps, side, blocked ? wobble * 0.25 : wobble);
                    }
                    squash(ps, support, jelly);
                }
                default -> {
                }
            }
        }
        ps.translate(0, -anchor, 0);
    }

    private static void twirl(PoseStack ps, Direction support, boolean tight, double u, double amp) {
        double start = 1 - 0.5 * Math.min(1, amp);
        double size = start + (1 - start) * out(u / 0.6);
        // beside a full block it stays small until the turn is nearly done, so its corners keep clear
        if (tight) size = Math.min(size, 0.72 + 0.28 * u * u * u * u);
        double yaw = -Math.toRadians(Tune.get(TURN)) * Math.min(1.2, amp) * Math.pow(1 - u, 1.8);
        double lift = Tune.get(LIFT) * amp * 4 * u * (1 - u);
        double stretch = 0.1 * amp * Math.sin(Math.PI * u);
        ps.translate(-support.getStepX() * lift, -support.getStepY() * lift, -support.getStepZ() * lift);
        ps.translate(0.5, 0.5, 0.5);
        ps.rotateAround(new Quaternionf().rotationY((float) yaw), 0, 0, 0);
        ps.scale((float) (size * (1 - 0.5 * stretch)), (float) (size * (1 + stretch)), (float) (size * (1 - 0.5 * stretch)));
        ps.translate(-0.5, -0.5, -0.5);
    }

    private static void fall(PoseStack ps, Direction support, Direction side, boolean blocked, double u, double amp) {
        double height = Tune.get(HEIGHT) * amp * (1 - u * u);
        ps.translate(-support.getStepX() * height, -support.getStepY() * height, -support.getStepZ() * height);
        if (support == Direction.DOWN) {
            double tilt = -Math.toRadians(Tune.get(WOBBLE)) * 0.7 * amp * Math.sin(Math.PI * u);
            rock(ps, side, blocked ? tilt * 0.25 : tilt);
        }
        squash(ps, support, 0.14 * amp * Math.sin(Math.PI * u));
        double size = 0.75 + 0.25 * out(u / 0.5);
        ps.translate(0.5, 0.5, 0.5);
        ps.scale((float) size, (float) size, (float) size);
        ps.translate(-0.5, -0.5, -0.5);
    }

    // turns about a bottom edge, top towards {@code side} for a positive angle: the edge on the side it leans to, so
    // no corner ever goes into the floor
    private static void rock(PoseStack ps, Direction side, double angle) {
        if (angle == 0) return;
        double way = Math.signum(angle);
        double x = 0.5 + 0.5 * way * side.getStepX(), z = 0.5 + 0.5 * way * side.getStepZ();
        ps.translate(x, 0, z);
        ps.rotateAround(new Quaternionf().rotationAxis((float) angle, side.getStepZ(), 0, -side.getStepX()), 0, 0, 0);
        ps.translate(-x, 0, -z);
    }

    // longer (above 0) or flatter (below) along the support's axis, about the face it stands on
    private static void squash(PoseStack ps, Direction support, double j) {
        double x = 0.5 + 0.5 * support.getStepX(), y = 0.5 + 0.5 * support.getStepY(), z = 0.5 + 0.5 * support.getStepZ();
        float along = (float) (1 + j), across = (float) (1 - 0.6 * j);
        ps.translate(x, y, z);
        ps.scale(support.getStepX() != 0 ? along : across, support.getStepY() != 0 ? along : across, support.getStepZ() != 0 ? along : across);
        ps.translate(-x, -y, -z);
    }

    private static double out(double a) {
        a = Math.min(1, Math.max(0, a));
        return 1 - (1 - a) * (1 - a);
    }
}
