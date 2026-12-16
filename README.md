<div align="center">

# 🌙 Nyx Client

**A feature-packed Fabric utility client for Minecraft 1.21.11 with a glassy, animated ClickGUI.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.11-62B47A?style=flat-square)
![Fabric](https://img.shields.io/badge/Loader-Fabric-DBD0B4?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)
![Version](https://img.shields.io/badge/Version-1.21.0-8A63FF?style=flat-square)

</div>

---

## ✨ Highlights

- **150+ modules** across Combat, Movement, Player, World, Render, Base Finder and Client
- **Glass ClickGUI**: 27 theme presets, rounded glass panels, blur, glow, open/close animations, an aurora + star background, click ripples, search, and risk dots on every module
- **HUD editor**: drag, snap (with guide lines) and scale every HUD element; undo, nudge and per-element reset
- **Custom particle engine**: hit sparks, glow orbs with real bouncing, trails, jump circles and slash trails, all with your own colors
- **Server Guard**: rates every module *Safe / Info / Gameplay* and automatically pauses risky ones on servers you haven't allowed (more below)
- **Configs and presets**: save, load and share setups, with built-in PvP / Visuals / Survival / Minimal presets and auto-loading per server
- **Optional license key system**: offline Ed25519-signed keys with expiry and optional HWID lock

## 📦 Modules at a glance

| Category | Examples |
|---|---|
| **Render** (51) | Nametags, ESP, StorageESP, BlockEntityDebug, TargetHUD, Keystrokes, PotionHUD, Radar, Fullbright (up to 1500%), Freecam, Zoom, Waypoints, HitSparks, GlowOrbs, SlashTrails, ChatBubbles, Cape, Cosmetics |
| **Combat** (33) | AutoArmor (enchantment-aware), AutoTotem, KillAura, TriggerBot, AutoCrystal, Surround, Velocity |
| **Movement** (29) | Sprint, ToggleSneak, Flight, ElytraFly, Step, Scaffold, NoSlow, Jesus |
| **Player** (21) | InventoryCleaner (junk, duplicates, worse gear), AutoTool, AutoEat, ChestStealer, ChatTimestamps, AutoReconnect |
| **World** (8) | AutoFarm, AutoMine, Nuker, LiquidFiller |
| **Base Finder** (9) | ActivityFinder, SoundFinder, ChunkFinder, NewChunks, StashFinder, TunnelFinder, RegionMap, LogoutSpots, BlockESP |
| **Client** (6) | ClickGUI, HUD, Notifications, HUDEditor, ServerGuard, MainMenu |

The full list, with every setting explained, is in **[docs/GUIDE.md](docs/GUIDE.md)**.

## 🛡️ Fair play and Server Guard

Many modules give you an unfair advantage, and **using them on servers that don't allow it will get you banned**, and it's unfair to other players. Nyx is meant for singleplayer, your own servers, and servers where these clients are allowed, such as anarchy servers.

To make that easy, **Server Guard** (on by default) rates every module:

| Rating | Meaning | Examples |
|---|---|---|
| 🟢 **Safe** | Only changes what you see, or copies a vanilla feature | HUD, cosmetics, particles, Zoom, Fullbright |
| 🟡 **Info** | Shows things you normally can't see (against most servers' rules) | ESP, Freecam, finders, Radar |
| 🔴 **Gameplay** | Changes what your client sends to the server | Combat, movement, automation |

New servers start in **Safe** mode, so only green modules work. Allow more per server with `.guard info` or `.guard open`; the choice is remembered.

## 🚀 Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for **Minecraft 1.21.11** and download [Fabric API](https://modrinth.com/mod/fabric-api).
2. Download the Nyx jar from **Releases** (or build it yourself, see below).
3. Put both jars into `.minecraft/mods` and start the Fabric profile.
4. Press **Right Shift** to open the ClickGUI.

## 🔨 Building from source

Requirements: **JDK 21** (e.g. [Temurin 21](https://adoptium.net/)) and internet access for the first build.

```bash
# Windows
build.bat            # jar ends up in /out
run.bat              # starts a test client with Nyx loaded

# Linux / macOS
./build.sh
./gradlew runClient
```

The first build downloads Gradle, Minecraft and the mappings (takes a few minutes).
If Gradle complains about versions, update `loader_version` / `fabric_version` in `gradle.properties` from [fabricmc.net/develop](https://fabricmc.net/develop/).

## 🎮 Controls

| Action | Input |
|---|---|
| Open / close GUI | Right Shift (rebindable on the ClickGUI module) |
| Toggle module | Left click |
| Open settings | Right click |
| Quick bind | Middle click a module, then press a key (Esc / Del = unbind) |
| Move / collapse panel | Drag header / right click header |
| Search | Just start typing while the GUI is open |
| HUD editor | "HUD Editor" button in the GUI, or `.hud` |

## 💬 Chat commands

Commands start with `.` and are never sent to the server. `.help` lists them all.

| Command | What it does |
|---|---|
| `.toggle <module>` | Turn a module on/off |
| `.friend add/remove/list <name>` | Manage friends |
| `.wp add/remove/list` | Waypoints |
| `.profile save/load/delete/list <name>` | Configs (also `.configs` for the GUI) |
| `.preset <pvp/visuals/survival/minimal>` | Apply a built-in preset |
| `.guard safe/info/open`, `.guard config <name>` | Server Guard mode and auto-config for the current server |
| `.hud` | Open the HUD editor |
| `.license` | Key status (only if you use the key system) |

## 🔑 License key system (optional)

Nyx can require a key before it works, which is handy if you share builds with friends.

- Run `keygen/keygen.bat` once. It creates a signing key pair and writes the **public** key into `LicenseKeys.java`. Then build.
- Run `keygen.bat` again to make keys: name, duration (`7d`, `1y`, `lifetime`...) and an optional HWID lock.
- **Never commit `keygen/keys/`**. The included `.gitignore` already excludes it.

## 📁 Files

| Path | Contents |
|---|---|
| `.minecraft/config/nyx/config.json` | Modules, settings, binds, GUI and HUD layout |
| `.minecraft/config/nyx/profiles/` | Saved configs (shareable `.json` files) |
| `.minecraft/config/nyx/servers.json` | Server Guard modes and linked configs |
| `.minecraft/config/nyx/license.key` | Your activated key |

## 🧩 Adding a module

```java
public class MyModule extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", "How fast", 1, 0, 5, 0.1));

    public MyModule() { super("MyModule", "Does a thing", Category.RENDER); }

    @Override public void onTick() { /* runs every tick while enabled */ }
}
```

Register it in `ModuleManager`, and it appears in the GUI, the config and the HUD editor automatically.
Other hooks: `onFrame`, `onHud`, `onWorldOverlay`, `onPreAttack`.

## 🤝 Contributing

Pull requests are welcome. Please keep new modules original (don't paste code from other clients), give every setting a short description, and add the module's risk rating in `guard/Risk.java` if it isn't obvious from its category.

## 🙌 Credits

- **[sniprrfire](https://github.com/sniprrfire)**: creator and maintainer
- **Claude** (Anthropic): contributor, helped build features, the GUI and the docs

## 📜 License

Released under the **[MIT License](LICENSE)**.

*Nyx Client is not affiliated with or endorsed by Mojang Studios or Microsoft. Minecraft is a trademark of Mojang Studios. Use at your own risk and respect each server's rules.*
