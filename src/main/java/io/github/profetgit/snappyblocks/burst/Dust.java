package io.github.profetgit.snappyblocks.burst;

import io.github.profetgit.snappyblocks.Clock;
import io.github.profetgit.snappyblocks.Config;
import io.github.profetgit.snappyblocks.Tune;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
//? if >=1.21.2 {
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.snappyblocks.RenderPass;
//?} else {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}

/**
 * The two dust placing effects ({@link Puff}), in the mod's own pixel clouds ({@link DustArt}), tinted a pale shade of the block.
 * Poof: small clouds swell round the foot of the block and tear apart. Shockwave: a ring of cloud rolls out along the
 * surface from under the block, with wisps racing on its front. Every motion is a function of age alone, which the
 * settings preview draws from too. A cloud's quad keeps its size, so its pixels do: the frames do the growing.
 *
 * <p>The clouds are not particles: the mod keeps them and draws them in the world itself, from the placed block's own
 * coordinates. Nothing that changes the particle system (particle, wind and performance mods) can move, darken or drop
 * them.
 */
public final class Dust {
    public enum Style { OFF, POOF, SHOCKWAVE }

    static final String SIZE = Tune.def("dust.size", 1);
    static final String SPEED = Tune.def("dust.speed", 1);
    /** How fast the clouds play: 2 halves every lifetime. */
    static final String PACE = Tune.def("dust.pace", 1);
    static final String ALPHA = Tune.def("dust.alpha", 1);
    static final String PUFFS = Tune.def("dust.poofs", 8);
    static final String WISPS = Tune.def("dust.wisps", 14);
    /** At pace 1: a poof lasts this many ticks, plus up to the spread; the ring this many; a wisp this many plus the spread. */
    private static final int POOF_LIFE = 8, POOF_SPREAD = 3, RING_LIFE = 8, WISP_LIFE = 5, WISP_SPREAD = 3;
    /** Half sizes (blocks) of the quads: 16 sprite pixels to a block. */
    public static final double POOF_HALF = 6 / 16.0, WISP_HALF = 3 / 16.0, RING_HALF = 24 / 16.0;
    /** The ring's radius (blocks) in each of its frames, as drawn. */
    private static final double[] RING_RADIUS = {10.5 / 16, 13.5 / 16, 16.0 / 16, 18.0 / 16, 19.5 / 16, 20.8 / 16, 21.7 / 16, 22.3 / 16};
    /** The share of its speed a poof keeps each tick. */
    private static final double DRAG = 0.72;
    /** Dust is this share of white, the rest the block's own map colour. */
    private static final double PALE = 0.68;
    private static final int PALE_COLOR = 0xF4EEE2;
    /** Clouds alive at once, at most: far more than a placement every tick makes. */
    private static final int CAP = 512;
    private static final List<Cloud> LIVE = new ArrayList<>();
    /** Clouds made, rings among them (test hooks). */
    public static int made, rings;
    /** Cloud quads drawn, those drawn with no light at all (test hooks). */
    public static int drawn, dim;
    /** Test hooks: leave a 2 block shift behind after the copies are drawn, as a leaking mod would (before 1.21.2); how far (blocks) the dust's view was from the copies' at the worst, and in how many frames it was measured. */
    public static boolean testLeak;
    public static double apartMax;
    public static int measured;

    private Dust() {}

    /** The dust the placing effect asks for. */
    public static Style style() {
        return switch (Puff.effect()) {
            case POOF -> Style.POOF;
            case SHOCKWAVE -> Style.SHOCKWAVE;
            default -> Style.OFF;
        };
    }

    /** Poofs or wisps per placement, after the particles video setting. */
    public static int count(Style s) {
        int n = (int) Math.round(Tune.get(s == Style.POOF ? PUFFS : WISPS) * Puff.strength());
        return switch (Minecraft.getInstance().options.particles().get()) {
            case MINIMAL -> 0;
            case DECREASED -> n / 2;
            default -> n;
        };
    }

    private static int paced(int ticks) {
        return Math.max(2, (int) Math.round(ticks / Math.max(0.2, Tune.get(PACE))));
    }

    /** A poof's lifetime in ticks; {@code r} in 0..1. */
    public static int poofLife(double r) {
        return paced(POOF_LIFE + (int) (r * (POOF_SPREAD + 1)));
    }

    public static int ringLife() {
        return paced(RING_LIFE);
    }

    /** A wisp's lifetime in ticks; {@code r} in 0..1. */
    public static int wispLife(double r) {
        return paced(WISP_LIFE + (int) (r * (WISP_SPREAD + 1)));
    }

    /** The longest-lived cloud of a style, in ticks. */
    public static int longest(Style s) {
        return s == Style.POOF ? poofLife(0.999) : ringLife();
    }

    /** The size factor of every cloud. */
    public static double size() {
        return Tune.get(SIZE);
    }

    /**
     * How wide the shockwave rolls for the placing strength: well under full size below 100% (GitHub issue 30), only a
     * little wider above it.
     */
    public static double reach() {
        double s = Puff.strength();
        return s < 1 ? 0.4 + 0.6 * s : 1 + 0.25 * (s - 1);
    }

    /** Half the width (blocks) of a sheet's quad as drawn. */
    public static double half(DustArt.Sheet s) {
        double base = s == DustArt.Sheet.RING ? RING_HALF * reach() : s == DustArt.Sheet.WISP ? WISP_HALF : POOF_HALF;
        return base * size();
    }

    /** The outward speed factor. */
    public static double speed() {
        return Tune.get(SPEED) * Config.get().amplitude() * (0.6 + 0.4 * Puff.strength());
    }

    /**
     * Where poof {@code i} of {@code n} leaves the contact face, as {@link Puff#ring}: evenly spaced along the four
     * edges and a little outside them. {@code r}, {@code s} in 0..1.
     */
    public static double[] ring(int i, int n, double r, double s) {
        int perSide = Math.max(1, (n + 3) / 4);
        double[] e = Puff.ring(i & 3, ((i >> 2) + 0.15 + 0.7 * r) / perSide - 0.5, s);
        int out = Math.abs(e[0]) > Math.abs(e[1]) ? 0 : 1;
        e[out] += Math.signum(e[out]) * 0.14;
        return e;
    }

    /** How far a poof has come after {@code t} ticks, in multiples of its first tick's step. */
    public static double travel(double t) {
        return (1 - Math.pow(DRAG, Math.max(0, t))) / (1 - DRAG);
    }

    /** How far off the surface a poof's centre is after {@code t} ticks (blocks): resting on it, then lifting. */
    public static double poofHeight(double t) {
        return POOF_HALF * size() * 0.46 + 0.007 * speed() * travel(t);
    }

    /** The radius (blocks) of the shockwave's front at {@code u} = age over the ring's life. */
    public static double radius(double u) {
        double at = Math.max(0, Math.min(1, u)) * (RING_RADIUS.length - 1);
        int i = Math.min(RING_RADIUS.length - 2, (int) at);
        return (RING_RADIUS[i] + (RING_RADIUS[i + 1] - RING_RADIUS[i]) * (at - i)) * size() * reach();
    }

    /** Opacity at {@code u} = age over life: full, thinning over the last half. */
    public static float alpha(DustArt.Sheet sheet, double u) {
        double full = sheet == DustArt.Sheet.RING ? 0.62 : sheet == DustArt.Sheet.WISP ? 0.78 : 0.64;
        double left = Math.min(1, Math.max(0, (1 - u) / 0.5));
        return (float) Math.max(0, Math.min(1, full * Tune.get(ALPHA) * (0.55 + 0.45 * Puff.strength()) * (0.35 + 0.65 * left)));
    }

    /** The tint for a block with map colour {@code mapColor} (0: none), as RGB. */
    public static int color(int mapColor) {
        if (mapColor == 0) return PALE_COLOR;
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            double c = (PALE_COLOR >> shift & 255) * PALE + (mapColor >> shift & 255) * (1 - PALE);
            out |= (int) Math.round(c) << shift;
        }
        return out;
    }

    /** How a cloud moves: its position (world) at an age in ticks. */
    @FunctionalInterface
    interface Path {
        void at(double age, double[] out);
    }

    /**
     * A cloud of {@code sheet}; {@code flat} (a unit normal) lays it on a surface, null faces it to the camera. It is
     * lit as at {@code lit} (null: where it is).
     */
    static void spawn(ClientLevel level, DustArt.Sheet sheet, Path path, double[] flat, double[] lit, int rgb, int life, boolean mirrored) {
        if (!DustArt.ready(sheet) || LIVE.size() >= CAP) return;
        Cloud c = new Cloud(level, sheet, path, flat, lit, rgb, life, mirrored);
        path.at(0, c.at);
        c.relight();
        LIVE.add(c);
        made++;
        if (sheet == DustArt.Sheet.RING) rings++;
    }

    static void clear() {
        LIVE.clear();
    }

    /** Clouds alive now (test hook). */
    public static int active() {
        return LIVE.size();
    }

    /** One cloud's quad, ready to be written: its corners relative to the camera, in the order that faces it. */
    private static final class Quad {
        final float[] x = new float[4], y = new float[4], z = new float[4], u = new float[4], v = new float[4];
        float r, g, b, a;
        int light;

        /**
         * Winds the quad round to face the camera (at the origin). One winding only: both would double the opacity where
         * nothing is culled. Worked out from the corners, since the camera's turn points the other way before 1.21.
         */
        void face(float cx, float cy, float cz) {
            float ax = x[1] - x[0], ay = y[1] - y[0], az = z[1] - z[0], bx = x[2] - x[0], by = y[2] - y[0], bz = z[2] - z[0];
            if ((ay * bz - az * by) * cx + (az * bx - ax * bz) * cy + (ax * by - ay * bx) * cz <= 0) return;
            for (float[] a4 : new float[][] {x, y, z, u, v}) {
                float swap = a4[1];
                a4[1] = a4[3];
                a4[3] = swap;
            }
        }
    }

    private static final class Cloud {
        final ClientLevel level;
        final DustArt.Sheet sheet;
        final Path path;
        final Quaternionf lie;
        final double[] lit;
        final int rgb, life;
        final boolean mirrored;
        final double born = Clock.now();
        final double[] at = new double[3];
        private int light = -1;

        Cloud(ClientLevel level, DustArt.Sheet sheet, Path path, double[] flat, double[] lit, int rgb, int life, boolean mirrored) {
            this.level = level;
            this.sheet = sheet;
            this.path = path;
            this.lie = flat == null ? null : new Quaternionf().rotationTo(0, 0, 1, (float) flat[0], (float) flat[1], (float) flat[2]);
            this.lit = lit;
            this.rgb = rgb;
            this.life = life;
            this.mirrored = mirrored;
        }

        // The ring's own spot is inside the block it came from, which is dark, so it is lit at {@code lit}; the others
        // where they are. A spot inside a solid block (the next block, when building fast) keeps the light it had.
        void relight() {
            double[] p = lit != null ? lit : at;
            BlockPos pos = BlockPos.containing(p[0], p[1], p[2]);
            if (!level.hasChunkAt(pos)) {
                light = Math.max(0, light);
            } else if (light < 0 || !level.getBlockState(pos).canOcclude()) {
//? if >=26.2 {
                light = net.minecraft.util.LightCoordsUtil.getLightCoords(level, pos);
//?} else if >=26.1 {
                /*light = net.minecraft.client.renderer.LevelRenderer.getLightCoords(level, pos);
*///?} else {
                /*light = net.minecraft.client.renderer.LevelRenderer.getLightColor(level, pos);
*///?}
            }
        }

        /** The quad at {@code age} ticks. Motion is smooth; the frame and the opacity step with the ticks. */
        Quad quad(double age, Vec3 cam, Quaternionf facing) {
            path.at(age, at);
            relight();
            if (light == 0) dim++;
            drawn++;
            Quad q = new Quad();
            q.light = light;
            double step = (double) Mth.floor(age) / life;
            int frame = sheet.frame(step);
            q.a = alpha(sheet, step);
            q.r = (rgb >> 16 & 255) / 255f;
            q.g = (rgb >> 8 & 255) / 255f;
            q.b = (rgb & 255) / 255f;
            float u0 = (float) (mirrored ? frame + 1 : frame) / sheet.frames, u1 = (float) (mirrored ? frame : frame + 1) / sheet.frames;
            float cx = (float) (at[0] - cam.x), cy = (float) (at[1] - cam.y), cz = (float) (at[2] - cam.z);
            Quaternionf turn = lie != null ? lie : facing;
            float h = (float) half(sheet);
            for (int i = 0; i < 4; i++) {
                int[] c = CORNERS[i];
                Vector3f p = new Vector3f(c[0], c[1], 0).rotate(turn).mul(h).add(cx, cy, cz);
                q.x[i] = p.x;
                q.y[i] = p.y;
                q.z[i] = p.z;
                q.u[i] = c[0] > 0 ? u1 : u0;
                q.v[i] = c[1] > 0 ? 0 : 1;
            }
            q.face(cx, cy, cz);
            return q;
        }
    }

    private static final int[][] CORNERS = {{1, -1}, {1, 1}, {-1, 1}, {-1, -1}};

    /** Drops finished clouds, and those of a level that is gone; the live one's age, or -1. */
    private static double age(Cloud c, double now) {
        double age = now - c.born;
        return c.level != Minecraft.getInstance().level || age >= c.life ? -1 : Math.max(0, age);
    }

//? if >=1.21.2 {
    /** With the block copies: each cloud is submitted as the game's own see-through geometry, which it sorts and draws. */
    static void submit(RenderPass pass) {
        if (LIVE.isEmpty() || pass.camera == null) return;
        double now = Clock.now();
        PoseStack ps = pass.ps;
        for (Iterator<Cloud> it = LIVE.iterator(); it.hasNext(); ) {
            Cloud c = it.next();
            double age = age(c, now);
            if (age < 0) {
                it.remove();
                continue;
            }
            Quad q = c.quad(age, pass.cam, pass.camera.orientation);
            // the pose stands at the cloud's centre, which is what see-through submits are ordered by
            float cx = (q.x[0] + q.x[2]) / 2, cy = (q.y[0] + q.y[2]) / 2, cz = (q.z[0] + q.z[2]) / 2;
            ps.pushPose();
            ps.translate(cx, cy, cz);
            pass.collector.submitCustomGeometry(ps, net.minecraft.client.renderer.rendertype.RenderTypes.text(DustArt.id(c.sheet)), (pose, out) -> {
                for (int i = 0; i < 4; i++) {
                    out.addVertex(pose, q.x[i] - cx, q.y[i] - cy, q.z[i] - cz).setColor(q.r, q.g, q.b, q.a).setUv(q.u[i], q.v[i]).setLight(q.light);
                }
            });
            ps.popPose();
        }
    }
//?} else {
    /*// The view the block copies were drawn with this frame: the game's model view with the frame's pose, the projection and the camera
    private static final Matrix4f VIEW = new Matrix4f(), PROJECTION = new Matrix4f();
    private static final Quaternionf seenRot = new Quaternionf();
    private static VertexSorting seenSorting;
    private static boolean seen;
    private static Vec3 seenCam = Vec3.ZERO;

    public static void forget() {
        seen = false;
    }

    public static void remember(PoseStack ps, Camera camera) {
        if (LIVE.isEmpty()) return;
        VIEW.set(RenderSystem.getModelViewMatrix()).mul(ps.last().pose());
        PROJECTION.set(RenderSystem.getProjectionMatrix());
        seenSorting = RenderSystem.getVertexSorting();
        seenCam = camera.getPosition();
        seenRot.set(camera.rotation());
        seen = true;
    }

    public static void leak(PoseStack ps) {
        if (!testLeak) return;
//? if >=1.21 {
        RenderSystem.getModelViewStack().translate(2, 0, 0);
        RenderSystem.applyModelViewMatrix();
//?} else {
        /^ps.translate(2, 0, 0);
^///?}
    }

    public static void unleak(PoseStack ps) {
        if (!testLeak) return;
//? if >=1.21 {
//?} else {
        /^ps.translate(-2, 0, 0);
^///?}
    }

    private static void measure(double[] at, Vec3 cam) {
        Vector4f a = VIEW.transform(new Vector4f((float) (at[0] - seenCam.x), (float) (at[1] - seenCam.y), (float) (at[2] - seenCam.z), 1));
        Vector4f b = new Matrix4f(RenderSystem.getModelViewMatrix()).transform(new Vector4f((float) (at[0] - cam.x), (float) (at[1] - cam.y), (float) (at[2] - cam.z), 1));
        apartMax = Math.max(apartMax, a.sub(b).length());
        measured++;
    }

    // Before 1.21.2: after the see-through terrain (LevelRendererMixin). Drawn with the view the block copies were drawn with, not
    // with whatever the game's matrices hold by now: a mod that leaves a shift on the frame's pose or the model view moves the
    // dust (and the particles) but not the copies. Without that view (the copies' hook did not run this frame): as it stands.
    public static void draw(Camera camera) {
        if (LIVE.isEmpty()) return;
        if (!seen) {
            drawAll(camera.getPosition(), camera.rotation(), false);
            return;
        }
        seen = false;
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
//? if >=1.21 {
        org.joml.Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.set(VIEW);
//?} else {
        /^PoseStack stack = RenderSystem.getModelViewStack();
        stack.pushPose();
        stack.last().pose().set(VIEW);
^///?}
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(PROJECTION, seenSorting);
        try {
            drawAll(seenCam, seenRot, true);
        } finally {
//? if >=1.21 {
            stack.popMatrix();
//?} else {
            /^stack.popPose();
^///?}
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
        }
    }

    private static void drawAll(Vec3 cam, Quaternionf rotation, boolean measuring) {
        double now = Clock.now();
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        for (Iterator<Cloud> it = LIVE.iterator(); it.hasNext(); ) {
            Cloud c = it.next();
            double age = age(c, now);
            if (age < 0) {
                it.remove();
                continue;
            }
            Quad q = c.quad(age, cam, rotation);
            RenderType type = RenderType.text(DustArt.id(c.sheet));
            VertexConsumer out = buffers.getBuffer(type);
            for (int i = 0; i < 4; i++) {
//? if >=1.21 {
                out.addVertex(q.x[i], q.y[i], q.z[i]).setColor(q.r, q.g, q.b, q.a).setUv(q.u[i], q.v[i]).setLight(q.light);
//?} else {
                /^out.vertex(q.x[i], q.y[i], q.z[i]).color(q.r, q.g, q.b, q.a).uv(q.u[i], q.v[i]).uv2(q.light).endVertex();
^///?}
            }
            if (measuring) measure(c.at, cam);
            buffers.endBatch(type);
        }
    }
*///?}
}
