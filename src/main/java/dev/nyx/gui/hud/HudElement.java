package dev.nyx.gui.hud;

import com.google.gson.JsonObject;
import net.minecraft.client.gui.DrawContext;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One movable piece of the HUD (a module like Keystrokes, or Watermark / ArrayList / Info).
 * While it draws, the shared box helpers report the area it covers; the HUD editor then
 * moves it with an offset and a scale applied as a transform around its own corner.
 * Offsets are relative to the element's own default spot, so layouts survive resolution changes.
 */
public final class HudElement {
    private static final Map<String, HudElement> ALL = new LinkedHashMap<>();
    private static HudElement current;

    public final String name;
    public float dx, dy, scale = 1f;

    // bounds of the last finished frame, in the element's own (untransformed) coordinates
    float bx, by, bw, bh;
    boolean has;
    long lastDrawn;
    // bounds being collected this frame
    private float fx0, fy0, fx1, fy1;
    private boolean frameHas, pushed;
    // the clamped offset actually used last frame (what the editor shows)
    float useDx, useDy;

    private HudElement(String name) { this.name = name; }

    public static HudElement get(String name) { return ALL.computeIfAbsent(name, HudElement::new); }
    public static Iterable<HudElement> all() { return ALL.values(); }

    /** Shared helpers (hudBox, HudText.box) call this; modules with custom drawing call it too. */
    public static void report(float x, float y, float w, float h) {
        HudElement e = current;
        if (e == null || w <= 0 || h <= 0) return;
        if (!e.frameHas) { e.fx0 = x; e.fy0 = y; e.fx1 = x + w; e.fy1 = y + h; e.frameHas = true; }
        else {
            e.fx0 = Math.min(e.fx0, x); e.fy0 = Math.min(e.fy0, y);
            e.fx1 = Math.max(e.fx1, x + w); e.fy1 = Math.max(e.fy1, y + h);
        }
    }

    public boolean moved() { return dx != 0 || dy != 0 || scale != 1f; }

    public void begin(DrawContext ctx) {
        current = this;
        frameHas = false;
        pushed = false;
        useDx = dx; useDy = dy;
        if (!moved() || !has) return;
        // keep it on screen even if the window got smaller
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        float w = bw * scale, h = bh * scale;
        float x = bx + dx, y = by + dy;
        if (x + w > sw) x = sw - w;
        if (y + h > sh) y = sh - h;
        if (x < 0) x = 0;
        if (y < 0) y = 0;
        useDx = x - bx; useDy = y - by;
        var m = ctx.getMatrices();
        m.pushMatrix();
        m.translate(bx + useDx, by + useDy);
        m.scale(scale, scale);
        m.translate(-bx, -by);
        pushed = true;
    }

    public void end(DrawContext ctx) {
        if (pushed) ctx.getMatrices().popMatrix();
        pushed = false;
        current = null;
        if (frameHas) {
            bx = fx0; by = fy0; bw = fx1 - fx0; bh = fy1 - fy0;
            has = true;
            lastDrawn = System.currentTimeMillis();
        }
    }

    /** Draws something as this element (begin + draw + end). */
    public void draw(DrawContext ctx, Runnable r) {
        begin(ctx);
        try { r.run(); } finally { end(ctx); }
    }

    /** True if it drew something recently (visible on the HUD right now). */
    public boolean visible() { return has && System.currentTimeMillis() - lastDrawn < 400; }

    // screen-space rectangle (what you see), for the editor
    public float sx() { return bx + useDx; }
    public float sy() { return by + useDy; }
    public float sw() { return bw * scale; }
    public float sh() { return bh * scale; }

    public void reset() { dx = dy = 0; scale = 1; }

    // ---- config ----

    public static JsonObject save() {
        JsonObject o = new JsonObject();
        for (HudElement e : ALL.values()) {
            if (!e.moved()) continue;
            JsonObject j = new JsonObject();
            j.addProperty("x", e.dx);
            j.addProperty("y", e.dy);
            j.addProperty("scale", e.scale);
            o.add(e.name, j);
        }
        return o;
    }

    public static void load(JsonObject o) {
        for (HudElement e : ALL.values()) e.reset();
        for (var en : o.entrySet()) {
            try {
                JsonObject j = en.getValue().getAsJsonObject();
                HudElement e = get(en.getKey());
                e.dx = j.get("x").getAsFloat();
                e.dy = j.get("y").getAsFloat();
                e.scale = Math.max(0.5f, Math.min(3f, j.get("scale").getAsFloat()));
            } catch (Exception ignored) {}
        }
    }
}
