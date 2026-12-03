package io.github.profetgit.snappyblocks.ui;

import io.github.profetgit.profetsettings.Ctx;
import io.github.profetgit.profetsettings.Gfx;
import io.github.profetgit.snappyblocks.Compat;
import io.github.profetgit.snappyblocks.Config;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;

// Placing animation (Pop, Twirl, Drop): two presses of the Use key. Bricks grow up from the ground, then a crafting table grows out of the face it
// is placed against, both along the real curve; Pop about the real pivot.
final class PopScene extends SnappyScene {
    // ms: the two placements, then the stage clears for the next round
    private static final float PERIOD = 3000, FIRST = 300, SECOND = 1250, CLEAR = 2650, CLEARED = 2900;

    @Override
    public void render(Gfx g, Ctx c, int x, int y, int w, int h) {
        float time = time(c, PERIOD);
        Diorama.Look bricks = Diorama.Look.all(tex("bricks"));
        Diorama.Look table = new Diorama.Look(tex("crafting_table_top"), tex("crafting_table_front"), tex("crafting_table_side"));
        int ox = x + (w - Diorama.W) / 2;
        // the bricks' spot; the table stands one block towards +z (lower left) of it
        float cx = ox + Diorama.AX + Diorama.HX / 2, floor = y + 64 + headroom(13, 23);
        float tx = Diorama.sx(cx, 0, 1), tf = Diorama.sy(floor, 0, 0, 1);
        String off = off("pop", Config.get().pop, Compat.placeAside);
        Diorama.backdrop(g, ox, y);
        double[] whole = {1, 1, 1};
        boolean pop = off == null, up = time < CLEARED;
        double t1 = (time - FIRST) / MS, t2 = (time - SECOND) / MS;
        boolean one = up && time >= FIRST, two = up && time >= SECOND;
        Matrix4f m1 = one ? arriving(t1, pop, false) : null, m2 = two ? arriving(t2, pop, true) : null;
        double first = one ? popped(t1, pop) : 0, second = two ? popped(t2, pop) : 0;
        // the table's pivot is the middle of the face the two share; its shadow stays on the ground
        float px = Diorama.sx(cx, 0, 0.5), py = Diorama.sy(floor, 0, 0.5, 0.5);
        if (m1 != null) Diorama.posedShadow(g, cx, floor, m1);
        else if (first > 0) Diorama.shadow(g, cx, floor, (float) first);
        if (m2 != null) Diorama.posedShadow(g, tx, tf, m2);
        else if (second > 0) Diorama.shadow(g, Diorama.sx(cx, 0, 0.5 + 0.5 * second), Diorama.sy(floor, 0, 0, 0.5 + 0.5 * second), (float) second);
        if (m1 != null) {
            Diorama.posed(g, cx, floor, bricks, m1);
        } else if (first > 0) {
            g.pushScale(cx, floor, (float) first, (float) first);
            Diorama.body(g, cx, floor, bricks, whole, -1);
            g.pop();
        }
        if (m2 != null) {
            Diorama.posed(g, tx, tf, table, m2);
        } else if (second > 0) {
            g.pushScale(px, py, (float) second, (float) second);
            Diorama.body(g, tx, tf, table, whole, -1);
            g.pop();
        }
        if (time >= CLEAR && time < CLEARED) Diorama.curtain(g, x, y, w, h, (time - CLEAR) / (CLEARED - CLEAR - 30));
        if (off != null) Diorama.note(g, x, y, w, h, off);
        boolean pressed = time >= FIRST - 60 && time < FIRST + 160 || time >= SECOND - 60 && time < SECOND + 160;
        key(g, c, Minecraft.getInstance().options.keyUse, x + w / 2f, y + 120, pressed);
    }

}
