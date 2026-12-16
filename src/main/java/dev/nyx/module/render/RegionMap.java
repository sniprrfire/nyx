package dev.nyx.module.render;

import dev.nyx.gui.Theme;
import dev.nyx.module.Category;
import dev.nyx.module.Module;
import dev.nyx.setting.BooleanSetting;
import dev.nyx.setting.ModeSetting;
import dev.nyx.setting.NumberSetting;
import dev.nyx.util.ChatUtil;
import dev.nyx.util.ColorUtil;
import dev.nyx.util.DonutRegions;
import dev.nyx.util.DonutRegions.Region;
import dev.nyx.util.Projection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.world.World;

/**
 * DonutSMP region map: the 9x9 region grid (50k squares, donut.auction numbering) as a HUD map, coloured by owning server region,
 * with your position, current shard/region readout, border distance, crossing alerts and 3D border walls.
 */
public class RegionMap extends Module {
    private final NumberSetting size = add(new NumberSetting("Size", "Map size in pixels", 117, 72, 225, 9));
    private final ModeSetting corner = add(new ModeSetting("Position", "", "Top Right", "Top Right", "Top Left", "Bottom Right", "Bottom Left"));
    private final NumberSetting offsetY = add(new NumberSetting("Offset Y", "Push the map down (e.g. below the ArrayList)", 0, 0, 300, 2));
    private final BooleanSetting numbers = add(new BooleanSetting("Numbers", "Draw the region number (1-81) in each square", true));
    private final BooleanSetting info = add(new BooleanSetting("Info Text", "Region number, square, region and border distance", true));
    private final BooleanSetting legend = add(new BooleanSetting("Legend", "Region color legend", false));
    private final NumberSetting alpha = add(new NumberSetting("Opacity", "", 190, 60, 255, 5));
    private final BooleanSetting notify = add(new BooleanSetting("Notify Crossing", "Chat message when you enter another shard", true));
    private final BooleanSetting borders = add(new BooleanSetting("Border Walls", "3D lines at nearby region borders", true));
    private final NumberSetting borderRange = add(new NumberSetting("Border Range", "Show walls within this many blocks", 128, 16, 512, 16))
            .visibleWhen(borders::isOn);

    private int lastShard = Integer.MIN_VALUE;

    public RegionMap() {
        super("RegionMap", "DonutSMP region map (donut.auction layout)", Category.BASE);
    }

    private boolean overworld() { return mc.world.getRegistryKey() == World.OVERWORLD; }

    @Override
    public String getSuffix() {
        if (!inGame() || !overworld()) return null;
        int s = DonutRegions.shardAt(mc.player.getX(), mc.player.getZ());
        return s < 0 ? "Outside" : "#" + s;
    }

    @Override
    public void onTick() {
        if (!overworld()) { lastShard = Integer.MIN_VALUE; return; }
        int s = DonutRegions.shardAt(mc.player.getX(), mc.player.getZ());
        if (s != lastShard && lastShard != Integer.MIN_VALUE && notify.isOn()) {
            Region r = DonutRegions.region(s);
            ChatUtil.info(s < 0 ? "Left the region grid" : "Entered region §f#" + s + "§7 – §f" + r.display);
        }
        lastShard = s;
    }

    /** HUD map (called from HudRenderer). */
    public void render(DrawContext ctx) {
        var font = mc.textRenderer;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        int cell = Math.max(8, size.getInt() / DonutRegions.N), map = cell * DonutRegions.N;
        int infoH = info.isOn() ? 22 : 0, legendH = legend.isOn() ? 40 : 0;
        int totalH = map + infoH + legendH;
        boolean right = corner.get().endsWith("Right"), bottom = corner.get().startsWith("Bottom");
        int x0 = right ? sw - map - 4 : 4;
        int y0 = bottom ? sh - totalH - 4 - offsetY.getInt() : 4 + offsetY.getInt();
        int a = alpha.getInt();

        if (dev.nyx.gui.Theme.glass() && dev.nyx.gui.Theme.gui().glassHud.isOn()) dev.nyx.gui.RenderUtil.hudBox(ctx, x0 - 4, y0 - 4, map + 8, totalH + 8);
        else ctx.fill(x0 - 2, y0 - 2, x0 + map + 2, y0 + totalH + 2, ColorUtil.withAlpha(0x0E0E12, a));
        dev.nyx.gui.hud.HudElement.report(x0 - 4, y0 - 4, map + 8, totalH + 8);

        boolean ow = overworld();
        int pr = ow ? DonutRegions.row(mc.player.getZ()) : -1, pc = ow ? DonutRegions.col(mc.player.getX()) : -1;
        for (int r = 0; r < DonutRegions.N; r++)
            for (int c = 0; c < DonutRegions.N; c++) {
                int shard = DonutRegions.SHARDS[r][c];
                Region reg = DonutRegions.region(shard);
                int cx = x0 + c * cell, cy = y0 + r * cell;
                int col = ColorUtil.withAlpha(ColorUtil.blend(reg.color, 0xFF000000, 0.35f), a);
                ctx.fill(cx, cy, cx + cell - 1, cy + cell - 1, col);
                if (r == pr && c == pc) {
                    int ac = Theme.accent();
                    ctx.fill(cx - 1, cy - 1, cx + cell, cy, ac);
                    ctx.fill(cx - 1, cy + cell - 1, cx + cell, cy + cell, ac);
                    ctx.fill(cx - 1, cy, cx, cy + cell - 1, ac);
                    ctx.fill(cx + cell - 1, cy, cx + cell, cy + cell - 1, ac);
                }
                if (numbers.isOn() && cell >= 12) {
                    String n = String.valueOf(shard);
                    var m = ctx.getMatrices();
                    m.pushMatrix();
                    float scale = cell >= 20 ? 1f : 0.5f;
                    m.translate(cx + cell / 2f, cy + cell / 2f - 4 * scale);
                    m.scale(scale, scale);
                    ctx.drawText(font, n, -font.getWidth(n) / 2, 0, 0xFFFFFFFF, true);
                    m.popMatrix();
                }
            }

        // player marker (exact position inside the grid)
        if (ow && pr >= 0 && pc >= 0) {
            double fx = (mc.player.getX() + DonutRegions.HALF) / (DonutRegions.CELL * DonutRegions.N);
            double fz = (mc.player.getZ() + DonutRegions.HALF) / (DonutRegions.CELL * DonutRegions.N);
            int px = x0 + (int) (fx * map), py = y0 + (int) (fz * map);
            ctx.fill(px - 2, py - 2, px + 2, py + 2, 0xFF000000);
            ctx.fill(px - 1, py - 1, px + 1, py + 1, 0xFFFFFFFF);
            double yaw = Math.toRadians(mc.player.getYaw());
            int hx = px + (int) Math.round(-Math.sin(yaw) * 6), hz = py + (int) Math.round(Math.cos(yaw) * 6);
            ctx.fill(hx - 1, hz - 1, hx + 1, hz + 1, Theme.accent());
        }

        int ty = y0 + map + 3;
        if (info.isOn()) {
            if (!ow) {
                ctx.drawText(font, "Nether/End: NA East", x0, ty, Theme.TEXT, true);
            } else if (pr < 0 || pc < 0) {
                ctx.drawText(font, "Outside the region grid", x0, ty, Theme.TEXT_DIM, true);
            } else {
                int shard = DonutRegions.SHARDS[pr][pc];
                Region reg = DonutRegions.region(shard);
                String l1 = "#" + shard + " " + DonutRegions.square(pr, pc) + "  " + reg.display;
                ctx.drawText(font, l1, x0, ty, reg == Region.UNKNOWN ? Theme.TEXT_DIM : reg.color, true);
                ctx.drawText(font, "Border " + nearestBorder(), x0, ty + 10, Theme.TEXT_DIM, true);
            }
            ty += infoH;
        }
        if (legend.isOn()) {
            Region[] rs = Region.values();
            for (int i = 0; i < rs.length - 1; i++) {
                int lx = x0 + (i % 2) * (map / 2), ly = ty + (i / 2) * 11;
                ctx.fill(lx, ly + 1, lx + 7, ly + 8, rs[i].color);
                ctx.drawText(font, rs[i].display, lx + 10, ly, Theme.TEXT, true);
            }
        }
    }

    /** "1,234 N" style distance to the closest shard edge. */
    private String nearestBorder() {
        double x = mc.player.getX(), z = mc.player.getZ();
        int c = DonutRegions.col(x), r = DonutRegions.row(z);
        double west = x - (-DonutRegions.HALF + c * DonutRegions.CELL), east = DonutRegions.CELL - west;
        double north = z - (-DonutRegions.HALF + r * DonutRegions.CELL), south = DonutRegions.CELL - north;
        double best = west; String dir = "W";
        if (east < best) { best = east; dir = "E"; }
        if (north < best) { best = north; dir = "N"; }
        if (south < best) { best = south; dir = "S"; }
        return String.format("%,d %s", (int) best, dir);
    }

    /** 3D border walls (called from the world overlay pass). */
    public void render3D(DrawContext ctx) {
        if (!borders.isOn() || !overworld()) return;
        double x = mc.player.getX(), z = mc.player.getZ(), y = mc.player.getY();
        double range = borderRange.get();
        int c = Theme.accent();
        for (int i = 0; i <= DonutRegions.N; i++) {
            double line = -DonutRegions.HALF + i * DonutRegions.CELL;
            if (Math.abs(x - line) < range) wall(ctx, line, true, z, y, range, c);
            if (Math.abs(z - line) < range) wall(ctx, line, false, x, y, range, c);
        }
    }

    /** Grid of lines on a vertical plane at X=line (alongX=true) or Z=line. */
    private static void wall(DrawContext ctx, double line, boolean xPlane, double along, double y, double range, int c) {
        double a0 = Math.max(-DonutRegions.HALF, along - range), a1 = Math.min(DonutRegions.HALF, along + range);
        int dim = ColorUtil.withAlpha(c, 110);
        for (int h = -2; h <= 4; h++) {
            double yy = Math.floor(y) + h * 8;
            if (xPlane) Projection.line3D(ctx, line, yy, a0, line, yy, a1, h == 0 ? 2f : 1f, h == 0 ? c : dim);
            else Projection.line3D(ctx, a0, yy, line, a1, yy, line, h == 0 ? 2f : 1f, h == 0 ? c : dim);
        }
        for (double a = Math.ceil(a0 / 16) * 16; a <= a1; a += 16) {
            if (xPlane) Projection.line3D(ctx, line, y - 16, a, line, y + 32, a, 1f, dim);
            else Projection.line3D(ctx, a, y - 16, line, a, y + 32, line, 1f, dim);
        }
    }
}
