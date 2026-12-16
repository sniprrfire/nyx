package dev.nyx.gui;

import dev.nyx.Nyx;
import dev.nyx.module.Module;
import dev.nyx.module.client.HudModule;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.Projection;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.ArrayList;
import java.util.List;

public final class HudRenderer {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    // reused every frame -> no garbage
    private static final List<Module> sorted = new ArrayList<>();
    private static final List<String> labels = new ArrayList<>();
    private static HudModule hud;
    private static dev.nyx.module.render.ESP esp;
    private static dev.nyx.module.render.StorageESP storage;
    private static dev.nyx.module.render.StashFinder stash;
    private static dev.nyx.module.render.BlockESP blocks;
    private static dev.nyx.module.render.LogoutSpots logouts;
    private static dev.nyx.module.render.ChunkFinder chunkFinder;
    private static dev.nyx.module.render.TunnelFinder tunnels;
    private static dev.nyx.module.render.NewChunks newChunks;
    private static dev.nyx.module.render.RegionMap regionWalls;
    private static dev.nyx.module.render.Waypoints waypoints;

    /** 3D boxes, tracers, labels. Drawn below the normal HUD so the hotbar/chat stay on top. */
    private static dev.nyx.module.render.Ambience ambience;

    public static void renderWorld(DrawContext ctx, RenderTickCounter tick) {
        if (!dev.nyx.license.License.valid()) return;
        if (mc.player == null || mc.world == null) return;
        if (ambience == null) ambience = Nyx.modules().get(dev.nyx.module.render.Ambience.class);
        if (ambience.isEnabled()) ambience.renderFilter(ctx); // also with F1 – it's part of the "look"
        if (mc.options.hudHidden) return;
        if (esp == null) {
            var m = Nyx.modules();
            esp = m.get(dev.nyx.module.render.ESP.class);
            storage = m.get(dev.nyx.module.render.StorageESP.class);
            stash = m.get(dev.nyx.module.render.StashFinder.class);
            blocks = m.get(dev.nyx.module.render.BlockESP.class);
            logouts = m.get(dev.nyx.module.render.LogoutSpots.class);
            chunkFinder = m.get(dev.nyx.module.render.ChunkFinder.class);
            tunnels = m.get(dev.nyx.module.render.TunnelFinder.class);
            newChunks = m.get(dev.nyx.module.render.NewChunks.class);
            regionWalls = m.get(dev.nyx.module.render.RegionMap.class);
            waypoints = m.get(dev.nyx.module.render.Waypoints.class);
        }
        if (!esp.isEnabled() && !storage.isEnabled() && !stash.isEnabled() && !blocks.isEnabled() && !logouts.isEnabled()
                && !chunkFinder.isEnabled() && !tunnels.isEnabled() && !newChunks.isEnabled()
                && !regionWalls.isEnabled() && !waypoints.isEnabled() && !Nyx.modules().anyWorldRenderer()
                && dev.nyx.particle.NyxParticles.isEmpty()) return;

        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        float td = tick.getTickProgress(false);
        if (!Projection.setup(td, sw, sh)) return; // works in 1st person, 3rd person and freecam

        dev.nyx.particle.ParticleRenderer.render(ctx, td);
        Nyx.modules().renderWorldOverlay(ctx, td, sw, sh);
        if (regionWalls.isEnabled()) regionWalls.render3D(ctx);
        if (waypoints.isEnabled()) waypoints.render2D(ctx, sw, sh);
        if (newChunks.isEnabled()) newChunks.render2D(ctx);
        if (chunkFinder.isEnabled()) chunkFinder.render2D(ctx, sw, sh);
        if (tunnels.isEnabled()) tunnels.render2D(ctx, sw, sh);
        if (blocks.isEnabled()) blocks.render2D(ctx, sw, sh);
        if (storage.isEnabled()) storage.render2D(ctx, sw, sh);
        if (stash.isEnabled()) stash.render2D(ctx, sw, sh);
        if (logouts.isEnabled()) logouts.render2D(ctx, sw, sh);
        if (esp.isEnabled()) esp.render2D(ctx, td, sw, sh);
    }

    private static dev.nyx.module.render.TargetHUD targetHud;
    private static dev.nyx.module.render.ArmorHUD armorHud;
    private static dev.nyx.module.render.RegionMap regionMap;

    public static void render(DrawContext ctx, RenderTickCounter tick) {
        if (!dev.nyx.license.License.valid()) return;
        if (hud == null) {
            hud = Nyx.modules().get(HudModule.class);
            targetHud = Nyx.modules().get(dev.nyx.module.render.TargetHUD.class);
            armorHud = Nyx.modules().get(dev.nyx.module.render.ArmorHUD.class);
            regionMap = Nyx.modules().get(dev.nyx.module.render.RegionMap.class);
        }
        // per-frame module hook (AimAssist smoothing etc.)
        Nyx.modules().onFrame(mc, tick.getTickProgress(false));
        if (mc.player != null && !mc.options.hudHidden) {
            float tp = tick.getTickProgress(false);
            if (targetHud.isEnabled()) hudEl(targetHud.getName()).draw(ctx, () -> targetHud.render(ctx, tp));
            if (armorHud.isEnabled()) hudEl(armorHud.getName()).draw(ctx, () -> armorHud.render(ctx));
            if (regionMap.isEnabled()) hudEl(regionMap.getName()).draw(ctx, () -> regionMap.render(ctx));
            Nyx.modules().renderHud(ctx, tick.getTickProgress(false));
        }
        if (!mc.options.hudHidden && !(mc.currentScreen instanceof ClickGui)) Toasts.render(ctx);
        if (!hud.isEnabled() || mc.options.hudHidden || mc.player == null) return;
        var font = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();

        if (hud.watermark.isOn()) hudEl("Watermark").draw(ctx, () -> renderWatermark(ctx));

        if (hud.arrayList.isOn()) hudEl("ArrayList").draw(ctx, () -> renderArrayList(ctx, sw));

        hudEl("Info").draw(ctx, () -> renderInfo(ctx, sh));
    }

    /** "SAFE" / "INFO" / "OPEN" while Server Guard is on and you're in a world. */
    private static String guardBadge() {
        var sg = Nyx.modules().get(dev.nyx.module.client.ServerGuardModule.class);
        if (sg == null || !sg.isEnabled() || !sg.badge.isOn() || dev.nyx.guard.ServerGuard.currentServer() == null) return null;
        return dev.nyx.guard.ServerGuard.mode().label.toUpperCase();
    }

    private static dev.nyx.gui.hud.HudElement hudEl(String n) { return dev.nyx.gui.hud.HudElement.get(n); }

    private static void renderWatermark(DrawContext ctx) {
        var font = mc.textRenderer;
        {
            String name = Nyx.NAME;
            if (glassHud()) {
                String info = " " + Nyx.VERSION + "  \u00B7  " + mc.getCurrentFps() + " fps";
                String badge = guardBadge();
                int bw = badge == null ? 0 : font.getWidth(badge) + 10;
                int w = font.getWidth(name) + font.getWidth(info) + 12 + bw;
                RenderUtil.hudBox(ctx, 4, 4, w, 15);
                ctx.drawText(font, name, 10, 8, Theme.accent(), false);
                ctx.drawText(font, info, 10 + font.getWidth(name), 8, Theme.TEXT_DIM, false);
                if (badge != null) {
                    int bx = 10 + font.getWidth(name) + font.getWidth(info) + 5;
                    int c = dev.nyx.guard.ServerGuard.mode().color;
                    RenderUtil.roundRect(ctx, bx, 7, font.getWidth(badge) + 6, 9, 3, ColorUtil.withAlpha(c, 60));
                    RenderUtil.roundOutline(ctx, bx, 7, font.getWidth(badge) + 6, 9, 3, 0.5f, ColorUtil.withAlpha(c, 200));
                    ctx.drawText(font, badge, bx + 3, 8, c, false);
                }
            } else {
                ctx.drawText(font, name, 4, 4, Theme.accent(), true);
                ctx.drawText(font, " " + Nyx.VERSION, 4 + font.getWidth(name), 4, Theme.TEXT_DIM, true);
                dev.nyx.gui.hud.HudElement.report(3, 3, font.getWidth(name + " " + Nyx.VERSION) + 2, 11);
            }
        }

    }

    private static void renderInfo(DrawContext ctx, int sh) {
        // bottom-left info lines (strings refreshed 4x per second)
        long now = System.currentTimeMillis();
        if (infoLines == null || now >= infoNext) {
            infoNext = now + 250;
            var p = mc.player;
            String c = null, pg = null, f = null;
            if (hud.coords.isOn()) {
                boolean nether = mc.world.getRegistryKey() == net.minecraft.world.World.NETHER;
                double k = nether ? 8 : 0.125;
                c = String.format("XYZ %.0f %.0f %.0f  [%.0f %.0f]", p.getX(), p.getY(), p.getZ(), p.getX() * k, p.getZ() * k);
            }
            if (hud.ping.isOn() && mc.getNetworkHandler() != null) {
                var entry = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
                if (entry != null) pg = "Ping " + entry.getLatency() + "ms";
            }
            if (hud.fps.isOn()) f = "FPS " + mc.getCurrentFps();
            infoLines = new String[]{f, pg, c};
        }
        int lines = 0;
        for (String l : infoLines) if (l != null) lines++;
        if (lines > 0) {
            int y = sh - 4 - lines * 10 - (mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen ? 14 : 0) - (glassHud() ? 3 : 0);
            dev.nyx.module.render.HudText.box(ctx, glassHud() ? 8 : 4, y, glassHud(), infoLines);
        }
    }

    // ArrayList: rows slide in from the right when a module turns on, slide out + collapse when it turns off.
    // Sorting / string building is cached (~7x per second); only the animation runs per frame.
    private static final class Row {
        final Module m;
        String name, suffix;
        int width, nameWidth;
        float slide;        // 0 = hidden off-screen, 1 = fully in
        float y = -1;       // smoothed y
        boolean alive;
        Row(Module m) { this.m = m; }
    }
    private static final java.util.Map<Module, Row> rows = new java.util.LinkedHashMap<>();
    private static final List<Row> order = new ArrayList<>();
    private static long alNextRebuild, alLastFrame;
    private static int alLastCount = -1;

    private static void rebuildArrayList() {
        var font = mc.textRenderer;
        for (Row r : rows.values()) r.alive = false;
        for (Module m : Nyx.modules().enabled()) {
            if (m == hud || m.getCategory() == dev.nyx.module.Category.CLIENT) continue;
            Row r = rows.computeIfAbsent(m, Row::new);
            r.alive = true;
        }
        order.clear();
        for (Row r : rows.values()) {
            r.name = r.m.getName();
            r.suffix = hud.suffixes.isOn() ? r.m.getSuffix() : null;
            r.nameWidth = font.getWidth(r.name);
            r.width = r.nameWidth + (r.suffix != null ? font.getWidth(" " + r.suffix) : 0);
            order.add(r);
        }
        boolean byLength = hud.sort.is("Length");
        order.sort((a, b) -> byLength ? Integer.compare(b.width, a.width) : a.name.compareToIgnoreCase(b.name));
        alLastCount = Nyx.modules().enabled().size();
    }

    private static void renderArrayList(DrawContext ctx, int sw) {
        long now = System.currentTimeMillis();
        if (now >= alNextRebuild || Nyx.modules().enabled().size() != alLastCount) {
            rebuildArrayList();
            alNextRebuild = now + 150;
        }
        float dt = alLastFrame == 0 ? 0.016f : Math.min(0.1f, (now - alLastFrame) / 1000f);
        alLastFrame = now;
        float k = 1 - (float) Math.exp(-12 * dt);

        var font = mc.textRenderer;
        boolean glass = glassHud();
        float rowH = glass ? 12 : 11;
        float y = glass ? 5 : 3;
        boolean removed = false;
        int idx = 0;
        for (Row r : order) {
            r.slide += ((r.alive ? 1 : 0) - r.slide) * k;
            if (!r.alive && r.slide < 0.02f) { rows.remove(r.m); removed = true; continue; }
            if (r.alive && r.slide > 0.995f) r.slide = 1;
            r.y = r.y < 0 ? y : r.y + (y - r.y) * k;
            float e = r.slide * r.slide * (3 - 2 * r.slide); // smoothstep
            int w = r.width;
            float x = sw - (w + (glass ? 8 : 4)) * e;
            int accent = Theme.accent(idx * 12);
            int a = (int) (255 * Math.min(1, e * 1.4f));
            float ry = r.y;
            if (glass) {
                if (hud.background.isOn())
                    RenderUtil.roundRect(ctx, x - 4, ry - 1, w + 8, 11, 3.5f, ColorUtil.withAlpha(Theme.glassTop(), (int) (0xA8 * e)));
                RenderUtil.roundRect(ctx, sw - 3f, ry, 1.5f, 9, 0.75f, ColorUtil.withAlpha(accent, a));
            } else {
                if (hud.background.isOn()) ctx.fill((int) x - 3, (int) ry - 1, sw, (int) ry + 10, ColorUtil.withAlpha(0x90000000, (int) (0x90 * e)));
                ctx.fill(sw - 1, (int) ry - 1, sw, (int) ry + 10, ColorUtil.withAlpha(accent, a));
            }
            ctx.drawText(font, r.name, (int) x, (int) ry + 1, ColorUtil.withAlpha(accent, Math.max(8, a)), !glass);
            if (r.suffix != null) ctx.drawText(font, " " + r.suffix, (int) x + r.nameWidth, (int) ry + 1, ColorUtil.withAlpha(Theme.TEXT_DIM, Math.max(8, a)), !glass);
            if (r.alive) dev.nyx.gui.hud.HudElement.report(sw - w - (glass ? 12 : 7), r.y - 1, w + (glass ? 12 : 7), 11);
            y += rowH * e;   // removed rows collapse smoothly
            idx++;
        }
        if (removed) order.removeIf(r -> !rows.containsKey(r.m));
    }

    private static String[] infoLines;
    private static long infoNext;

    private static boolean glassHud() { return Theme.glass() && Theme.gui().glassHud.isOn(); }

    private static String label(Module m) {
        String s = hud.suffixes.isOn() ? m.getSuffix() : null;
        return s == null ? m.getName() : m.getName() + " " + s;
    }
}
