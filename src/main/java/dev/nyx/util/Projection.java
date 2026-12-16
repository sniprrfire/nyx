package dev.nyx.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3x2fStack;

/**
 * World -> screen projection with plain math. Used for 3D wireframe boxes, tracers and labels.
 * Lines are clipped against the camera near plane, so boxes stay correct even when you stand inside them.
 * Everything is drawn on an overlay layer, so it is always visible through walls.
 * Call {@link #setup} once per frame before using anything else.
 */
public final class Projection {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final double NEAR = 0.05;

    private static double camX, camY, camZ;
    private static double rx, ry, rz, ux, uy, uz, fx, fy, fz;
    private static double focal;
    private static int halfW, halfH;
    private static boolean valid;

    /** Screen coordinates written by {@link #project}. */
    public static double sx, sy;
    /** Pixels per block at the last projected point (perspective size), 0 when behind the camera. */
    public static double scale;

    // scratch buffers (render thread only)
    private static final double[] corners = new double[24];

    private Projection() {}

    public static boolean setup(float tickDelta, int screenW, int screenH) {
        if (mc.player == null || mc.world == null) return valid = false;
        var fc = dev.nyx.Nyx.modules().get(dev.nyx.module.render.Freecam.class);
        boolean freecam = fc != null && fc.isEnabled();
        valid = true;

        double yaw, pitch;
        if (freecam) {
            camX = fc.lerpX(tickDelta); camY = fc.lerpY(tickDelta); camZ = fc.lerpZ(tickDelta);
            yaw = Math.toRadians(fc.yaw);
            pitch = Math.toRadians(fc.pitch);
        } else if (mc.options.getPerspective().isFirstPerson()) {
            Vec3d cam = mc.player.getCameraPosVec(tickDelta);
            camX = cam.x; camY = cam.y; camZ = cam.z;
            boolean ov = CameraOverride.active();
            yaw = Math.toRadians(ov ? CameraOverride.yaw() : mc.player.getYaw(tickDelta));
            pitch = Math.toRadians(ov ? CameraOverride.pitch() : mc.player.getPitch(tickDelta));
        } else {
            // third person: rebuild vanilla's camera (behind or in front of the player, 4 blocks, clipped by blocks)
            boolean detached = CameraOverride.active();
            float yd = detached ? CameraOverride.yaw() : mc.player.getYaw(tickDelta);
            float pd = detached ? CameraOverride.pitch() : mc.player.getPitch(tickDelta);
            if (mc.options.getPerspective().isFrontView()) { yd += 180f; pd = -pd; }
            yaw = Math.toRadians(yd);
            pitch = Math.toRadians(pd);
            Vec3d eye = mc.player.getCameraPosVec(tickDelta);
            Vec3d look = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
            double dist = 4.0;
            Vec3d wanted = eye.subtract(look.multiply(dist));
            var hit = mc.world.raycast(new net.minecraft.world.RaycastContext(eye, wanted,
                    net.minecraft.world.RaycastContext.ShapeType.VISUAL, net.minecraft.world.RaycastContext.FluidHandling.NONE, mc.player));
            if (hit.getType() != net.minecraft.util.hit.HitResult.Type.MISS) dist = Math.max(0.2, hit.getPos().distanceTo(eye) - 0.2);
            camX = eye.x - look.x * dist; camY = eye.y - look.y * dist; camZ = eye.z - look.z * dist;
        }
        double sinY = Math.sin(yaw), cosY = Math.cos(yaw), sinP = Math.sin(pitch), cosP = Math.cos(pitch);

        fx = -sinY * cosP; fy = -sinP; fz = cosY * cosP;
        rx = -cosY; ry = 0; rz = -sinY;
        ux = ry * fz - rz * fy;
        uy = rz * fx - rx * fz;
        uz = rx * fy - ry * fx;

        halfW = screenW / 2;
        halfH = screenH / 2;

        // include sprint/speed FOV changes so boxes don't drift while sprinting
        double fovDeg = mc.options.getFov().getValue();
        float effect = mc.options.getFovEffectScale().getValue().floatValue();
        fovDeg *= mc.player.getFovMultiplier(true, effect);
        focal = halfH / Math.tan(Math.toRadians(fovDeg) / 2);
        return true;
    }

    public static boolean isValid() { return valid; }

    public static int screenW() { return halfW * 2; }
    public static int screenH() { return halfH * 2; }

    public static double distanceSq(double x, double y, double z) {
        double dx = x - camX, dy = y - camY, dz = z - camZ;
        return dx * dx + dy * dy + dz * dz;
    }

    /** Point projection. Returns false when behind the camera (sx/sy then point toward the screen edge). */
    public static boolean project(double x, double y, double z) {
        double dx = x - camX, dy = y - camY, dz = z - camZ;
        double cx = dx * rx + dy * ry + dz * rz;
        double cy = dx * ux + dy * uy + dz * uz;
        double cz = dx * fx + dy * fy + dz * fz;
        if (cz < NEAR) {
            scale = 0;
            double len = Math.max(1e-6, Math.sqrt(cx * cx + cy * cy));
            sx = halfW + cx / len * 10000;
            sy = halfH - cy / len * 10000;
            return false;
        }
        sx = halfW + cx / cz * focal;
        sy = halfH - cy / cz * focal;
        scale = focal / cz;
        return true;
    }

    // ---------------------------------------------------------------- 3D

    /** Draws a 3D line between two world points, clipped at the near plane. */
    public static void line3D(DrawContext ctx, double x1, double y1, double z1, double x2, double y2, double z2, float width, int color) {
        double ax = x1 - camX, ay = y1 - camY, az = z1 - camZ;
        double bx = x2 - camX, by = y2 - camY, bz = z2 - camZ;
        edge(ctx,
                ax * rx + ay * ry + az * rz, ax * ux + ay * uy + az * uz, ax * fx + ay * fy + az * fz,
                bx * rx + by * ry + bz * rz, bx * ux + by * uy + bz * uz, bx * fx + by * fy + bz * fz,
                width, color);
    }

    /** Edge in camera space: clip, project, draw. */
    private static void edge(DrawContext ctx, double ax, double ay, double az, double bx, double by, double bz, float width, int color) {
        if (az < NEAR && bz < NEAR) return;
        if (az < NEAR) { double t = (NEAR - az) / (bz - az); ax += (bx - ax) * t; ay += (by - ay) * t; az = NEAR; }
        else if (bz < NEAR) { double t = (NEAR - bz) / (az - bz); bx += (ax - bx) * t; by += (ay - by) * t; bz = NEAR; }
        line(ctx, halfW + ax / az * focal, halfH - ay / az * focal, halfW + bx / bz * focal, halfH - by / bz * focal, width, color);
    }

    private static final int[][] EDGES = {
            {0, 1}, {2, 3}, {4, 5}, {6, 7},   // along X
            {0, 2}, {1, 3}, {4, 6}, {5, 7},   // along Y
            {0, 4}, {1, 5}, {2, 6}, {3, 7}};  // along Z

    /** 3D wireframe box (12 edges), perspective-correct. */
    public static void box3D(DrawContext ctx, Box b, float width, int color) {
        box3D(ctx, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, width, color);
    }

    public static void box3D(DrawContext ctx, double x1, double y1, double z1, double x2, double y2, double z2, float width, int color) {
        boolean anyFront = false;
        for (int i = 0; i < 8; i++) {
            double dx = ((i & 1) == 0 ? x1 : x2) - camX;
            double dy = ((i & 2) == 0 ? y1 : y2) - camY;
            double dz = ((i & 4) == 0 ? z1 : z2) - camZ;
            double cz = dx * fx + dy * fy + dz * fz;
            corners[i * 3] = dx * rx + dy * ry + dz * rz;
            corners[i * 3 + 1] = dx * ux + dy * uy + dz * uz;
            corners[i * 3 + 2] = cz;
            if (cz >= NEAR) anyFront = true;
        }
        if (!anyFront) return;
        for (int[] e : EDGES) {
            int a = e[0] * 3, c = e[1] * 3;
            edge(ctx, corners[a], corners[a + 1], corners[a + 2], corners[c], corners[c + 1], corners[c + 2], width, color);
        }
    }

    // faces as corner indices (bit0 = x, bit1 = y, bit2 = z), ordered around the face
    private static final int[][] FACES = {
            {0, 2, 6, 4}, {1, 3, 7, 5},   // -X, +X
            {0, 1, 5, 4}, {2, 3, 7, 6},   // -Y, +Y
            {0, 1, 3, 2}, {4, 5, 7, 6}};  // -Z, +Z
    private static final double[] FX = new double[8], FY = new double[8];

    /**
     * Filled box: only the (max 3) faces turned toward the camera, each split into small affine pieces
     * so close boxes keep their perspective. Faces crossing the near plane are skipped (outline still shows).
     */
    public static void boxFill(DrawContext ctx, double x1, double y1, double z1, double x2, double y2, double z2, int color) {
        if ((color >>> 24) == 0) return;
        boolean any = false;
        for (int i = 0; i < 8; i++) {
            double dx = ((i & 1) == 0 ? x1 : x2) - camX;
            double dy = ((i & 2) == 0 ? y1 : y2) - camY;
            double dz = ((i & 4) == 0 ? z1 : z2) - camZ;
            double cz = dx * fx + dy * fy + dz * fz;
            if (cz < NEAR) { FX[i] = Double.NaN; continue; }
            FX[i] = halfW + (dx * rx + dy * ry + dz * rz) / cz * focal;
            FY[i] = halfH - (dx * ux + dy * uy + dz * uz) / cz * focal;
            any = true;
        }
        if (!any) return;
        boolean[] visible = {camX < x1, camX > x2, camY < y1, camY > y2, camZ < z1, camZ > z2};
        double sw = halfW * 2, sh = halfH * 2;
        for (int f = 0; f < 6; f++) {
            if (!visible[f]) continue;
            int[] q = FACES[f];
            if (Double.isNaN(FX[q[0]]) || Double.isNaN(FX[q[1]]) || Double.isNaN(FX[q[2]]) || Double.isNaN(FX[q[3]])) continue;
            double minX = Math.min(Math.min(FX[q[0]], FX[q[1]]), Math.min(FX[q[2]], FX[q[3]]));
            double maxX = Math.max(Math.max(FX[q[0]], FX[q[1]]), Math.max(FX[q[2]], FX[q[3]]));
            double minY = Math.min(Math.min(FY[q[0]], FY[q[1]]), Math.min(FY[q[2]], FY[q[3]]));
            double maxY = Math.max(Math.max(FY[q[0]], FY[q[1]]), Math.max(FY[q[2]], FY[q[3]]));
            if (maxX < 0 || maxY < 0 || minX > sw || minY > sh) continue; // off screen
            double size = Math.max(maxX - minX, maxY - minY);
            if (size < 0.75) continue;
            int n = (int) Math.max(1, Math.min(6, size / 45));
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    cell(ctx, q, i / (double) n, (i + 1) / (double) n, j / (double) n, (j + 1) / (double) n, color);
        }
    }

    /** Bilinear point on face q at (u, v) -> TMP. */
    private static final double[] TMP = new double[2];
    private static void bilerp(int[] q, double u, double v) {
        double ax = FX[q[0]] + (FX[q[1]] - FX[q[0]]) * u, ay = FY[q[0]] + (FY[q[1]] - FY[q[0]]) * u;
        double bx = FX[q[3]] + (FX[q[2]] - FX[q[3]]) * u, by = FY[q[3]] + (FY[q[2]] - FY[q[3]]) * u;
        TMP[0] = ax + (bx - ax) * v; TMP[1] = ay + (by - ay) * v;
    }

    private static void cell(DrawContext ctx, int[] q, double u0, double u1, double v0, double v1, int color) {
        bilerp(q, u0, v0); double ox = TMP[0], oy = TMP[1];
        bilerp(q, u1, v0); double ex = TMP[0] - ox, ey = TMP[1] - oy;
        bilerp(q, u0, v1); double fx2 = TMP[0] - ox, fy2 = TMP[1] - oy;
        if (ex * fy2 - ey * fx2 < 0) { // keep the same winding (same parallelogram, edges swapped)
            double tx = ex, ty = ey; ex = fx2; ey = fy2; fx2 = tx; fy2 = ty;
        }
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        // unit square -> parallelogram (origin, edge u, edge v)
        m.mul(new org.joml.Matrix3x2f((float) ex, (float) ey, (float) fx2, (float) fy2, (float) ox, (float) oy));
        ctx.fill(0, 0, 1, 1, color);
        m.popMatrix();
    }

    /** Centered text label at a world position (e.g. above a box). */
    public static void label(DrawContext ctx, String text, double x, double y, double z, int color) {
        if (!project(x, y, z)) return;
        var font = mc.textRenderer;
        int w = font.getWidth(text);
        int lx = (int) sx - w / 2, ly = (int) sy - 10;
        ctx.fill(lx - 2, ly - 2, lx + w + 2, ly + 9, 0x90000000);
        ctx.drawText(font, text, lx, ly, color, false);
    }

    // ---------------------------------------------------------------- 2D

    /**
     * One rotated quad per line. The segment is first clipped to the screen (Liang-Barsky),
     * which keeps its direction exact even when an endpoint projects thousands of pixels away.
     */
    public static void line(DrawContext ctx, double x1, double y1, double x2, double y2, float thickness, int color) {
        final double pad = 8;
        double minX = -pad, minY = -pad, maxX = halfW * 2 + pad, maxY = halfH * 2 + pad;
        double dx = x2 - x1, dy = y2 - y1;
        double t0 = 0, t1 = 1;
        double[] p = {-dx, dx, -dy, dy};
        double[] q = {x1 - minX, maxX - x1, y1 - minY, maxY - y1};
        for (int i = 0; i < 4; i++) {
            if (p[i] == 0) {
                if (q[i] < 0) return; // parallel and outside
                continue;
            }
            double r = q[i] / p[i];
            if (p[i] < 0) { if (r > t1) return; if (r > t0) t0 = r; }
            else { if (r < t0) return; if (r < t1) t1 = r; }
        }
        double ax = x1 + t0 * dx, ay = y1 + t0 * dy;
        double bx = x1 + t1 * dx, by = y1 + t1 * dy;

        double ldx = bx - ax, ldy = by - ay;
        float len = (float) Math.sqrt(ldx * ldx + ldy * ldy);
        if (len < 0.5f) return;
        Matrix3x2fStack m = ctx.getMatrices();
        m.pushMatrix();
        m.translate((float) ax, (float) ay);
        m.rotate((float) Math.atan2(ldy, ldx));
        m.translate(0, -thickness / 2f);   // center the line on its path
        m.scale(len, thickness);
        ctx.fill(0, 0, 1, 1, color);        // unit quad scaled to the segment: no int rounding of the length
        m.popMatrix();
    }

    /** Tracer from screen origin to the world point. */
    public static void tracer(DrawContext ctx, double ox, double oy, double x, double y, double z, float width, int color) {
        project(x, y, z);
        line(ctx, ox, oy, sx, sy, width, color);
    }
}
