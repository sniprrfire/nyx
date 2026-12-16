package dev.nyx.module;

import dev.nyx.module.client.ClickGuiModule;
import dev.nyx.module.client.HudModule;
import dev.nyx.module.client.Panic;
import dev.nyx.module.client.MainMenu;
import dev.nyx.module.combat.*;
import dev.nyx.module.movement.*;
import dev.nyx.module.player.*;
import dev.nyx.module.render.*;
import dev.nyx.module.world.*;
import net.minecraft.client.MinecraftClient;

import java.util.*;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final Map<Class<? extends Module>, Module> byClass = new HashMap<>();
    private final EnumMap<Category, List<Module>> byCategory = new EnumMap<>(Category.class);

    /** Cached list of enabled modules for the HUD; rebuilt only when something is toggled. */
    private final List<Module> enabledCache = new ArrayList<>();
    private boolean dirty = true;

    public void init() {
        register(new TriggerBot());
        register(new AutoTotem());
        register(new Strafe());
        register(new Sprint());
        register(new NoJumpDelay());
        register(new ESP());
        register(new Fullbright());
        register(new FastPlace());
        register(new AutoRespawn());
        register(new MiddleClickFriend());
        register(new AutoCrystal());
        register(new AutoArmor());
        register(new AutoWalk());
        register(new SafeWalk());
        register(new StorageESP());
        register(new AutoTool());
        register(new AutoEat());
        register(new ChestStealer());
        register(new StashFinder());
        register(new BlockESP());
        register(new LogoutSpots());
        register(new Freecam());
        register(new Zoom());
        register(new AutoClicker());
        // --- added in 1.1 ---
        register(new AimAssist());
        register(new Hitbox());
        register(new WTap());
        register(new ShieldBreaker());
        register(new MaceSwap());
        register(new NoMissDelay());
        register(new AutoDoubleHand());
        register(new AnchorMacro());
        register(new AutoPot());
        register(new ElytraSwap());
        register(new TargetHUD());
        register(new ArmorHUD());
        // --- added in 1.2: base finding ---
        register(new ChunkFinder());
        register(new TunnelFinder());
        register(new NewChunks());
        // --- added in 1.3 ---
        register(new KillAura());
        register(new Velocity());
        register(new Step());
        register(new FastBreak());
        // --- added in 1.5: movement ---
        register(new Flight());
        register(new ElytraFly());
        register(new Spider());
        register(new Jesus());
        register(new Parkour());
        register(new NoSlow());
        // --- added in 1.6 ---
        register(new RegionMap());
        register(new Waypoints());
        // --- added in 1.7 ---
        register(new Keystrokes());
        register(new PotionHUD());
        register(new CompassBar());
        register(new SessionInfo());
        register(new Crosshair());
        register(new JumpCircles());
        register(new Breadcrumbs());
        register(new FakePlayer());
        register(new AutoReplenish());
        register(new Panic());
        // --- added in 1.8: visuals ---
        register(new Ambience());
        register(new WorldParticles());
        register(new Trails());
        register(new TargetESP());
        register(new HitParticles());
        register(new BlockHighlight());
        register(new NoRender());
        // --- added in 1.9: menus + cosmetics ---
        register(new MainMenu());
        register(new Cape());
        register(new Cosmetics());
        // --- added in 1.10 ---
        register(new Freelook());
        register(new ToggleSneak());
        register(new Clock());
        register(new SaturationHUD());
        register(new ItemCounter());
        register(new InventoryHUD());
        register(new ServerInfo());
        register(new FlightHUD());
        register(new ChunkBorders());
        register(new LightOverlay());
        register(new ChatTimestamps());
        register(new AutoText());
        // --- added in 1.11: Meteor / Krypton style modules ---
        register(new Criticals());
        register(new AutoWeapon());
        register(new Surround());
        register(new AutoLog());
        register(new HoverTotem());
        register(new KeyPearl());
        register(new AutoEXP());
        register(new HighJump());
        register(new AirJump());
        register(new FastClimb());
        register(new ReverseStep());
        register(new AntiVoid());
        register(new NoFall());
        register(new AntiAFK());
        register(new AutoFish());
        register(new InventoryCleaner());
        register(new Nametags());
        register(new HoleESP());
        register(new Trajectories());
        // --- added in 1.12: more Meteor-style modules ---
        register(new AntiBot());
        register(new Offhand());
        register(new SelfTrap());
        register(new AutoTrap());
        register(new AutoWeb());
        register(new HoleFiller());
        register(new BowAimbot());
        register(new Anchor());
        register(new Scaffold());
        register(new GUIMove());
        register(new BoatFly());
        register(new Blink());
        register(new XCarry());
        register(new AutoReconnect());
        register(new Spammer());
        register(new Notifier());
        register(new Nuker());
        register(new AutoBreed());
        register(new AutoShearer());
        register(new AutoNametag());
        register(new LiquidFiller());
        register(new SpawnProofer());
        register(new AutoMine());
        register(new VoidESP());
        register(new BreakIndicators());
        // --- added in 1.14 ---
        register(new Radar());
        register(new DamageNumbers());
        register(new KillEffects());
        register(new Hitmarker());
        register(new ArmorAlert());
        register(new AntiHunger());
        register(new AutoGap());
        register(new TargetStrafe());
        register(new Glide());
        register(new AutoJump());
        // --- added in 1.15 ---
        register(new CrystalAura());
        register(new LongJump());
        register(new EntitySpeed());
        register(new NoWeb());
        register(new PearlTracker());
        register(new CityESP());
        register(new BlockInfo());
        register(new SpeedGraph());
        register(new PlayerList());
        register(new AutoFarm());
        register(new BlockEntityDebug());
        register(new ActivityFinder());
        register(new SoundFinder());
        register(new HitSparks());
        register(new GlowOrbs());
        register(new ChatBubbles());
        register(new SlashTrails());
        register(new dev.nyx.module.client.Notifications());
        register(new dev.nyx.module.client.HudEditorModule());
        register(new dev.nyx.module.client.ServerGuardModule());
        register(new HudModule());
        register(new ClickGuiModule());

        for (Category c : Category.values()) byCategory.putIfAbsent(c, new ArrayList<>());
        byCategory.values().forEach(l -> l.sort(Comparator.comparing(Module::getName)));
    }

    private void register(Module m) {
        modules.add(m);
        byClass.put(m.getClass(), m);
        byCategory.computeIfAbsent(m.getCategory(), c -> new ArrayList<>()).add(m);
    }

    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        // index loop: no iterator allocation per tick
        for (int i = 0, n = modules.size(); i < n; i++) {
            Module m = modules.get(i);
            if (m.isEnabled()) m.onTick();
        }
    }

    public void onClientTick() {
        for (int i = 0, n = modules.size(); i < n; i++) {
            Module m = modules.get(i);
            if (m.isEnabled()) m.onClientTick();
        }
    }

    public void onPreAttack(net.minecraft.entity.Entity target) {
        for (int i = 0, n = modules.size(); i < n; i++) {
            Module m = modules.get(i);
            if (m.isEnabled()) m.onPreAttack(target);
        }
    }

    public void renderHud(net.minecraft.client.gui.DrawContext ctx, float td) {
        for (int i = 0, n = modules.size(); i < n; i++) {
            Module m = modules.get(i);
            if (!m.isEnabled()) continue;
            var e = dev.nyx.gui.hud.HudElement.get(m.getName());
            e.begin(ctx);
            try { m.onHud(ctx, td); } finally { e.end(ctx); }
        }
    }

    public boolean anyWorldRenderer() {
        for (int i = 0, n = modules.size(); i < n; i++) {
            Module m = modules.get(i);
            if (m.isEnabled() && m.rendersWorld()) return true;
        }
        return false;
    }

    public void renderWorldOverlay(net.minecraft.client.gui.DrawContext ctx, float td, int sw, int sh) {
        for (int i = 0, n = modules.size(); i < n; i++) {
            Module m = modules.get(i);
            if (m.isEnabled() && m.rendersWorld()) m.onWorldOverlay(ctx, td, sw, sh);
        }
    }

    public void onFrame(MinecraftClient mc, float tickDelta) {
        if (mc.player == null || mc.world == null) return;
        for (int i = 0, n = modules.size(); i < n; i++) {
            Module m = modules.get(i);
            if (m.isEnabled()) m.onFrame(tickDelta);
        }
    }

    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> clazz) { return (T) byClass.get(clazz); }

    public Module get(String name) {
        for (Module m : modules) if (m.getName().equalsIgnoreCase(name)) return m;
        return null;
    }

    public List<Module> all() { return modules; }
    public List<Module> inCategory(Category c) { return byCategory.get(c); }

    public void markDirty() { dirty = true; }

    public List<Module> enabled() {
        if (dirty) {
            enabledCache.clear();
            for (Module m : modules) if (m.isEnabled()) enabledCache.add(m);
            dirty = false;
        }
        return enabledCache;
    }

    public boolean isListDirty() { return dirty; }
}
