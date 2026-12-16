package dev.nyx.module;

import dev.nyx.Nyx;
import dev.nyx.setting.Setting;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<Setting<?>> settingsView = Collections.unmodifiableList(settings);

    private boolean enabled;
    private int key; // GLFW key code, -1 = none

    protected Module(String name, String description, Category category, int defaultKey) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.key = defaultKey;
    }

    protected Module(String name, String description, Category category) {
        this(name, description, category, -1);
    }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    /** Lets helper objects (e.g. ParticleSettings) register settings on a module. */
    public <S extends Setting<?>> S addSetting(S setting) { return add(setting); }

    public void toggle() {
        // clicking a paused module (off, but waiting to come back) = "I don't want it anymore"
        if (!enabled && dev.nyx.guard.ServerGuard.isPaused(this)) { dev.nyx.guard.ServerGuard.unpause(this); return; }
        setEnabled(!enabled);
    }

    /** For modules that should be on by default (call from the constructor; no hooks run, config can still turn it off). */
    protected void enabledByDefault() { enabled = true; defaultOn = true; }
    private boolean defaultOn;
    public boolean isDefaultOn() { return defaultOn; }

    private static long lockMsgAt;

    public void setEnabled(boolean state) {
        if (state == enabled) return;
        if (state && !dev.nyx.license.License.valid()) {
            // locked client: nothing turns on without a valid key
            long now = System.currentTimeMillis();
            if (mc.player != null && now - lockMsgAt > 3000) {
                lockMsgAt = now;
                dev.nyx.util.ChatUtil.info("\u00a7cNyx is locked: " + dev.nyx.license.License.message(dev.nyx.license.License.status())
                        + ". \u00a77Use \u00a7f.license <key>");
            }
            return;
        }
        if (state && dev.nyx.guard.ServerGuard.blocks(this)) return; // not allowed on this server
        if (!state) dev.nyx.guard.ServerGuard.unpause(this);           // turned off by you: don't bring it back later
        apply(state);
    }

    /** Server Guard pausing / restoring: skips the guard check (never the license check). */
    public void setEnabledUnchecked(boolean state) {
        if (state == enabled || (state && !dev.nyx.license.License.valid())) return;
        apply(state);
    }

    private void apply(boolean state) {
        enabled = state;
        if (state) onEnable(); else onDisable();
        Nyx.modules().markDirty();
        dev.nyx.gui.Toasts.onToggle(this, state);
    }

    /** Called right before this client attacks an entity (any source: you, TriggerBot, AutoClicker...). */
    public void onPreAttack(net.minecraft.entity.Entity target) {}

    /** Called every frame while enabled and in a world (for smooth things like rotations). */
    public void onFrame(float tickDelta) {}

    /** Normal HUD layer (screen space). Called every frame while enabled. */
    public void onHud(net.minecraft.client.gui.DrawContext ctx, float tickDelta) {}

    /** World overlay layer: Projection is set up, so box3D/line3D/label work. Override rendersWorld() too. */
    public void onWorldOverlay(net.minecraft.client.gui.DrawContext ctx, float tickDelta, int sw, int sh) {}

    /** Return true if this module draws in onWorldOverlay. */
    public boolean rendersWorld() { return false; }

    /** Called every client tick while enabled, even without a world (menus, disconnect screen). */
    public void onClientTick() {}

    /** Called every client tick while enabled and in a world. */
    public void onTick() {}
    protected void onEnable() {}
    protected void onDisable() {}

    /** Short text shown next to the name in the module list HUD (e.g. current mode). */
    public String getSuffix() { return null; }

    protected static boolean inGame() { return mc.player != null && mc.world != null; }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public Category getCategory() { return category; }
    public List<Setting<?>> getSettings() { return settingsView; }
    public boolean isEnabled() { return enabled; }
    public int getKey() { return key; }
    public void setKey(int key) { this.key = key; }
}
