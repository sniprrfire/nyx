# Nyx Client: full feature guide and changelog

Lightweight utility client with a Krypton-style ClickGUI.

## Requirements
- **JDK 21** (Temurin 21 recommended), Minecraft 1.21.11, Fabric Loader ≥ 0.18, Fabric API

## Build (Windows)
- **Double-click `build.bat`** → the finished jar lands in the `out` folder
- **Double-click `run.bat`** → starts a 1.21.11 test client with Nyx loaded

Or from a terminal: `gradlew.bat build` / `gradlew.bat runClient` (Linux/macOS: `./build.sh`, `./gradlew runClient`).
The first build downloads Gradle 9.2.1, Minecraft and the mappings automatically (a few minutes, needs internet).
Copy the jar from `out` into `%APPDATA%\.minecraft\mods` together with Fabric API.

If Gradle complains about versions, take the current values for 1.21.11 from https://fabricmc.net/develop/
and put them in `gradle.properties` (loader_version, fabric_version, loom_version).

## Controls
| Action | Input |
|---|---|
| Open/close GUI | Right Shift (rebindable on the ClickGUI module) |
| Toggle module | Left click |
| Show settings | Right click |
| Quick bind | Middle click on a module, then press a key (Esc/Del = unbind) |
| Move panel / collapse | Drag header / right click header |
| Slider | Drag, or right click (−step), Shift+right click (+step) |
| Mode | Left click = next, right click = previous |
| Search | Just type while the GUI is open, Backspace/Esc to clear |
| Scroll panels | Mouse wheel |

Config: `.minecraft/config/nyx/config.json` (saved when closing the GUI and on game exit, written atomically).

## Modules (156)
- **Combat:** TriggerBot, AutoClicker (min/max CPS), AutoCrystal, AutoTotem, AutoArmor
  - *new in 1.1:*
  - AimAssist – per-frame smooth aim toward the closest target in an FOV cone (range, FOV, speed, jitter, head/chest/feet, vertical, only-while-clicking, through-walls)
  - Hitbox – bigger crosshair hit margin for players/hostiles/passives
  - WTap – sprint reset after hits (WTap or STap, ticks, chance %)
  - ShieldBreaker – swaps to an axe and hits players who are blocking, then swaps back
  - MaceSwap – uses the mace for hits while falling, then swaps back
  - NoMissDelay – removes the 10-tick lockout after swinging at air
  - AutoDoubleHand – totem into the main hand on low health or after an offhand pop
  - AnchorMacro – hold right click on an anchor: glowstone charge → detonate with your explode slot
  - AutoPot – throws splash Instant Health at your feet when low
  - *new in 1.3:*
  - KillAura – attacks the best target around you: range + wall range, FOV, priority (distance/health/angle), rotations (none/snap/smooth), cooldown or CPS mode, only-weapon, pause-while-eating, crit timing.
    *1.5:* **Free Camera** – in third person the aura turns your player while your mouse keeps controlling the camera; **Move Fix** keeps WASD relative to the camera
  - Velocity – knockback control: Reduce (horizontal/vertical %) or Jump Reset
- **Movement:** Sprint, ToggleSneak *(new in 1.10)*, NoJumpDelay, AutoWalk, SafeWalk, ElytraSwap *(bind it; swaps elytra ↔ best chestplate)*, Step, Strafe, Flight, ElytraFly, Spider, Jesus, Parkour, NoSlow *(last six new in 1.5)*
  - Sprint *(fixed in 1.3)* – **Omni** really sprints sideways/backwards now (mixin keeps vanilla from cancelling it).
    **Bhop** launches you in the direction you *move* (not where you look), **Bhop Speed** Vanilla/Custom with a speed
    multiplier (1.0 ≈ vanilla sprint jump, scales with Speed potions), **Air Strafe** lets you steer mid-air without losing speed. *1.4:* bhop now works in every direction (setting is now **Bhop Directions: All/Forward**)
  - Flight – Velocity (hover, WASD + Space/Shift) or Vanilla (creative-style) with speed settings. Servers without allow-flight will kick you
  - ElytraFly – accelerates you where you look while gliding (no fireworks), max speed, Space/Shift up/down, optional no-drop
  - Spider – climb walls by walking into them
  - Jesus – walk on water/lava (Solid) or bob at the surface (Float); hold Shift to dive
  - Parkour – jumps automatically at the very edge of a block
  - NoSlow – full speed while eating, drinking, blocking or drawing a bow
  - Strafe – instant direction changes, no momentum: velocity always follows your keys at normal walk/sprint speed; Instant Stop, In Air, Speed multiplier, pauses on ice
- **Render:** Waypoints *(1.6 – `.wp add`, death waypoints, labels with distance)*,
  - *new in 1.7:* Keystrokes (WASD/mouse/space with CPS), PotionHUD (effects with level + time, blinks before running out), CompassBar (compass strip at the top with waypoint markers and heading), SessionInfo (session time, distance travelled, speed, deaths), Crosshair (Cross/Dot/Circle/T, size, gap, thickness, outline, dynamic gap, theme color), JumpCircles (fading rings when you jump), Breadcrumbs (line along the path you walked)
  - *new in 1.8 (visuals, all client-side only):*
    - Ambience – your own time of day (Day/Sunset/Night/Midnight/Sunrise/Custom 0–24000/Cycle), weather (Server/Clear/Rain/Thunder) and a color filter (Tint/Gradient/Vignette with colors + strength). The server's real time and weather don't change
    - WorldParticles – ambient snow, ash, sparkles, spores, glow or enchant particles around you
    - Trails – particle trail behind you (sparkles, flame, soul fire, hearts, notes, cloud)
    - TargetESP – animated ring / double ring / box on the last entity you hit
    - HitParticles – particle burst on hits (crit, magic, hearts, flame, sparkles, totem)
    - BlockHighlight – thicker theme-colored outline on the block you look at
    - NoRender – hide fire overlay, hurt cam shake, vignette and nether portal overlay
  - *new in 1.9:*
    - Cape *(on by default)* – Nyx capes generated in code: Nyx (night sky + crescent moon), Galaxy, Accent (follows your theme), Sunset, Ocean, Flame, Rainbow, Mono. Optional animation, also on your elytra and the FakePlayer. Client-side only
    - *new in 1.10:* Freelook (look around without turning, Hold/Toggle, default key Left Alt), Clock (real + game time + day), SaturationHUD (hunger/saturation bars + held-food preview), ItemCounter (totems, pearls, apples, arrows, XP, rockets, food), InventoryHUD (3×9 inventory on screen), ServerInfo (address, ping, players, brand, estimated TPS), FlightHUD (elytra speed, altitude, ground distance, pitch, durability, rockets, vertical speed), ChunkBorders, LightOverlay (red X = mobs can spawn, yellow X = only at night)
    - Cosmetics – halo, neon wings (Angel / Dragon / Butterfly, flapping faster while airborne), china hat and a particle aura; visible in third person (F5); theme color or custom color
 
  - ESP – 3D Box / Glow / Both, tracers per type, name+distance+health labels, *Base Entities* (item frames, armor stands, storage minecarts)
  - StorageESP – 3D boxes on chests, ender chests, shulkers, barrels, spawners, other; tracers
  - Fullbright
  - Freecam – camera flies freely (WASD, Space/Shift up/down, Sprint = faster), player stays frozen; ESP works inside freecam
  - Zoom – lower FOV + sensitivity while enabled (bind it to a key)
  - TargetHUD *(new)* – Krypton-style card: name, distance, animated health bar, winning/losing, armor + held items
  - ArmorHUD *(new)* – your armor durability next to the hotbar + totem counter
- **Base Finder** *(own GUI panel since 1.2)*:
  - RegionMap – DonutSMP region map using the **donut.auction/regions layout**: 81 squares of 50,000 blocks (−225k to +225k), numbered 1–81 left→right, top→bottom; spawn (0,0) is #41 NA East. All regions are built in with the same colors as donut.auction (EU Central blue, EU West green, NA East orange, NA West yellow, Asia purple, Oceania red). HUD map with your position + facing, current number/square/region, distance to the next border, chat message when you cross into another region, optional 3D border lines. Nether/End show "NA East".
    If DonutSMP changes the layout, override single squares: `.region set here EU West` or `.region set 41 NA East` (saved to `config/nyx/donut_regions.json`); `.region get [number]`, `.region list`, `.region reload`
  - ChunkFinder *(new)* – "sus chunk" finder: scores chunks by **rotated deepslate** (generated deepslate is always upright, placed deepslate often isn't) and **underground light** (torches, lanterns, froglights… below a Y you set). Box + label per chunk, boxes on every indicator block, chat alert, log to `config/nyx/chunks.txt`
  - TunnelFinder *(new)* – finds straight, enclosed player-dug tunnels (1×2 or 1×3, min length, Y range), log to `config/nyx/tunnels.txt`
  - NewChunks *(new)* – liquid-flow chunk tracing: **red** = freshly generated (liquids still settling), **green** = already generated before you came (someone was here). Follow green trails through red terrain
  - StashFinder – flags chunks with many storage blocks; chat alert, 3D box + label + tracer, logged to `config/nyx/stashes.txt`
  - BlockESP – beacons, respawn anchors, beds, nether portals, enchanting tables, anvils, brewing stands, crafters, obsidian (incremental scan, palette skip)
  - LogoutSpots – box + name + "x min ago" where players disconnected

  *Tips:* Strongholds, mineshafts and ancient cities add a few lights → raise ChunkFinder *Min Score* if you get false hits.
  NewChunks depends on how the server sends block updates; on heavily modified servers (Folia, some Paper setups) it can be unreliable.

- **Player:** ChatTimestamps *(new)*, AutoText *(new – hotkeys for your own chat messages/commands: `.autotext add F6 /home base`)*, FakePlayer *(new – client-side dummy for testing)*, AutoReplenish *(new – refills low hotbar stacks)*, FastBreak, FastPlace, AutoRespawn, MiddleClickFriend, AutoTool, AutoEat, ChestStealer
- **Client:** ClickGUI, HUD

**3D rendering:** all ESPs draw perspective-correct 3D wireframe boxes (clipped at the camera, visible through walls)
on an overlay layer. That avoids the new 1.21.9+ render pipeline API entirely, so it's robust across 1.21.x builds.
Works in first person; sprint FOV is compensated. View bobbing off = pixel-perfect alignment.

**Range:** unlimited – everything the client has loaded (render distance / server entity tracking).


## New in 1.11 (Meteor / Krypton style)
- **Combat:** Criticals (Packet/Jump), AutoWeapon (best sword/axe before every hit, keeps a held mace), Surround (obsidian around your feet, centers you, ender chest fallback), AutoLog (disconnect on low health / no totems / player nearby), HoverTotem (hover a totem in your inventory → offhand + hotbar totem slot), KeyPearl (one key: switch, throw pearl / wind charge / snowball / XP, switch back), AutoEXP (throws XP bottles to mend armor below a %)
- **Movement:** HighJump, AirJump (per press or hold, max jumps), FastClimb, ReverseStep, AntiVoid (Hover/Bounce)
- **Player:** NoFall (on-ground packet), AntiAFK (jump/swing/rotate/sneak on a timer), AutoFish (reels on the bobber splash sound, recasts), InventoryCleaner (drops bad food, seeds, stone, mob drops)
- **Render:** Nametags (health, ping, distance, armor + held items with durability %), HoleESP (bedrock/mixed/obsidian safe holes), Trajectories (bow, crossbow, trident, pearls, snowballs, eggs, potions, XP bottles, wind charges; marks the entity it would hit)


## New in 1.12 (more Meteor-style modules, new **World** panel)
- **Combat:** AntiBot (combat modules ignore fake players: not in tab list / invalid name / invisible without gear), Offhand (crystal / gapple / shield / totem, totem on low health or long falls, sword-gap; turn AutoTotem off), SelfTrap, AutoTrap (nearest enemy), AutoWeb, HoleFiller (obsidian or webs, only holes near enemies), BowAimbot (drop + movement prediction, smoothing)
- **Movement:** Anchor (pulls you into holes), Scaffold (tower, extend, safe walk), GUIMove (walk/jump/sprint + arrow-key look with menus open), BoatFly, Blink (holds movement packets, ghost box, auto release)
- **Player:** XCarry (keep items in the 2×2 crafting grid), AutoReconnect, Spammer (lines from `config/nyx/spam.txt`, `.spam reload`), Notifier (visual range + totem pop counter)
- **World:** Nuker (All / Flatten / Smash / Same Type), AutoBreed, AutoShearer, AutoNametag, LiquidFiller, SpawnProofer (slabs/buttons/carpets), AutoMine
- **Render:** VoidESP, BreakIndicators (what other players are mining, with name + %)


## New in 1.13: Nyx particle engine
Every particle module now uses **Nyx's own particles** instead of vanilla ones (no `ParticleManager`, no vanilla textures).
Pixel-art shapes are drawn on the overlay layer with perspective size, interpolation, fade, glow and optional block collision.

Shared particle settings on **HitParticles, Trails, WorldParticles and Cosmetics (Aura)**:
- **Shape:** Dot, Star, Spark (stretches along its motion), Heart, Snowflake, Ring, Diamond, Cross, Moon
- **Color Mode:** Custom (one color), Gradient (Particle Color → Particle Color 2 over its life), Theme (GUI accent), Rainbow
- **Particle Color / Particle Color 2**, **Particle Size**, **Lifetime**, **Glow**

Per-module motion:
- HitParticles – Pattern: Burst / Fountain / Ring / Spiral, Speed, Gravity (particles fall and settle on blocks)
- Trails – Motion: Float / Rise / Fall / Still / Flame, Hide 1st Person
- WorldParticles – Motion: Snow (lands on blocks) / Fireflies / Drift / Rise / Twinkle
- Cosmetics Aura – Orbit / Helix / Rise, amount, optional "use cosmetic color"

Max 3000 particles at once, recycled (no garbage per particle).


## New in 1.14: Glass GUI + more themes + more modules
**Glass style** (ClickGUI → Style: Glass / Flat): translucent rounded panels with a light edge, an accent light strip under
each header, soft shadows, background blur, glowing status dots, pill toggles, round slider knobs, chip-style mode/bind values,
category icons, glass tooltip + search bar. HUD watermark, ArrayList, TargetHUD and Radar use the same glass look (Glass HUD).
- **Rounded corners fixed:** corners are now drawn in real screen pixels with anti-aliased edges, so they're round at
  every GUI scale instead of stair-stepped. Corner Radius is adjustable (0–12).
- New ClickGUI settings: Style, Corner Radius, Blur, Shadows, Glow, Icons, Glass Opacity, Glass HUD
- **16 new theme presets:** Glass, Neon, Cyber, Frost, Void, Synthwave, Crimson, Blood Moon, Sunset, Gold, Lime, Toxic,
  Mint, Arctic, Lavender, Royal (27 total)

New modules:
- **Combat:** AutoGap (eats golden apples when low), TargetStrafe (circles the nearest enemy, shows the circle)
- **Movement:** Glide, AutoJump
- **Player:** ArmorAlert (chat + flashing HUD warning), AntiHunger (no sprint hunger)
- **Render:** Radar (glass, circle/square, rotating, colors per type), DamageNumbers (floating damage/heal numbers),
  KillEffects (custom lightning bolt / Nyx particle burst / soul ring on kills, with particle color settings),
  Hitmarker (X on the crosshair, red on crits)


## New in 1.15: performance + unified HUD + more modules
**ClickGUI performance**
- Rounded shapes are now drawn from small cached anti-aliased mask textures (9-slice): a rounded rect, outline, shadow or
  glow is ~5–9 draw calls instead of one call per pixel row. A panel went from thousands of quads per frame to well under 100.
- Shadow/glow are a single blurred texture instead of 8 stacked layers.
- Module rows that are scrolled or animated out of view are skipped (only their position is updated for clicks).

**HUD: same design, less work per frame**
- Every HUD element uses the same glass box as the ClickGUI (`RenderUtil.hudBox`): watermark, ArrayList, coords/ping/FPS,
  PotionHUD, Keystrokes, InventoryHUD, ItemCounter, CompassBar, ArmorHUD, RegionMap, SaturationHUD bars, TargetHUD,
  Clock, ServerInfo, SessionInfo and the new HUDs. Turn off "Glass HUD" (ClickGUI) for the old flat look.
- ArrayList sorting/string building is cached (rebuilt ~7x per second, instantly when modules toggle).
- Clock, ServerInfo, SessionInfo and the bottom-left info lines rebuild their text 4x per second instead of every frame;
  ItemCounter counts the inventory on the tick instead of every frame.

New modules:
- **Combat:** CrystalAura (auto place + break with estimated target/self damage, anti-suicide, offhand support, render)
- **Movement:** LongJump, EntitySpeed (faster mounts), NoWeb (cobwebs, optional berry bushes / powder snow)
- **Render:** PearlTracker (landing spot + thrower of every pearl), CityESP (enemy surround blocks you can mine),
  BlockInfo (glass box with what you look at), SpeedGraph (glass speed graph), PlayerList (nearby players, health, distance)
- **World:** AutoFarm (harvest + replant wheat, carrots, potatoes, beetroot, nether wart)

## New in 1.21: base finding
- **ActivityFinder (new):** heatmap of where other players are active right now, built from the block packets the server sends: blocks placed, broken or swapped, doors and levers, chests / shulkers / barrels opened, other players mining. Natural changes (liquids, fire, crops, leaves, snow/ice, copper aging, falling sand, sculk...) and anything near you are ignored. Heat cools down (Cooldown = half-life), alerts in chat + `activity.txt`, HUD list of the hottest chunks, flashing markers per event.
- **SoundFinder (new):** markers where sounds come from (chests, doors, anvils, portals, pistons, explosions, eating, pearls...), merged repeats (x3), expanding rings, HUD list. **Global events** (wither spawned, dragon died, end portal opened) arrive with real coordinates from anywhere in the world and are always shown and announced. Rare sounds are logged to `sounds.txt`.
- **ChunkFinder reworked:** no more flagging every cave. Scores real base evidence (base blocks, underground storage/crafting, redstone, *clusters* of lights, 3+ rotated deepslate), ignores chunks with natural structures, and by default needs two different kinds of evidence. Sensitivity Low / Medium / High / Custom, colored by score, labels say why it was flagged.
- **NewChunks:** squares are always drawn at ground level (sea level of the dimension) instead of following your height; merged areas with soft fill and glowing borders, distance fade.
- **StashFinder / ChunkFinder:** filled glowing boxes.

## New in 1.20
- **Fullbright:** "Gamma" mode raises the vanilla Brightness option up to 1500%, with no night-vision tint. Your old brightness comes back when you turn it off.
- **Nametags redesign:** glass card, health as number / hearts / %, animated health bar (gold = absorption, white = damage just taken), ping colored by lag, distance, gamemode, totem pop counter, armor and items with durability bars, enchant levels (P4, U3, M...), held item name, distance scaling, Hide Vanilla, Self.
- **InventoryCleaner:** Bad Potions, Glass Bottles, Saplings & Flowers, Low Durability (with Except Mending), Protect Named, Protect Shulkers, and a Notify toast.

## New in 1.19: BlockEntityDebug
ESP for every **block entity** the server sends you: chests, barrels, shulkers, ender chests, furnaces, hoppers, signs, spawners, trial spawners, vaults, beacons, banners, beds, heads, command and structure blocks and more.
- 8 categories, each with its own toggle and color: Storage, Machines, Signs, Spawners, Redstone, Decoration, Technical, Other.
- Outline, fill or both, with distance fade, tracers, labels and **sign text**.
- **Packet Activity:** a block flashes when the server sends a live packet about it: a chest being opened, a sign edited, a note block, piston or spawner update.
- HUD summary with counts per category (movable in the HUD editor).
- Optimized: rescans on an interval, only draws the nearest N, fills only the faces facing you, and labels only the nearest 40.
- Server Guard rates it **Info** (yellow).

## New in 1.18: Server Guard
Every module now has a **risk rating**, shown as a dot in the ClickGUI:
- **Green (Safe):** only changes what you see (HUD, cosmetics, effects, Zoom...) or copies a vanilla feature.
- **Yellow (Info):** shows things you shouldn't see (ESP, Freecam, finders, Radar...). Against most servers' rules.
- **Red (Gameplay):** changes what you send to the server (combat, movement, automation). Ban risk.

**Server Guard** (Client category, on by default) remembers a mode per server:
- **Safe:** only green modules. This is the default for every new server.
- **Info:** green + yellow.
- **Open:** everything, for your own server, anarchy servers or anywhere cheats are allowed. This is the default in singleplayer.

When you join, modules the server doesn't allow are **paused**: switched off and shown with a pulsing lock. They come back on by themselves on servers that allow them, and they stay "on" in your saved config. Trying to turn on a locked module shows a toast instead. Clicking a paused module forgets it.
The watermark shows a SAFE / INFO / OPEN badge, and a toast tells you the mode every time you join.

Commands:
- `.guard`: mode of the current server
- `.guard safe` / `.guard info` / `.guard open`: set it for this server (it's remembered)
- `.guard config <name>`: load that saved config automatically every time you join this server (`.guard config none` to unlink)
- `.guard forget`, `.guard list`, `.guard risk <module>`

Per-server settings are saved in `config/nyx/servers.json`.

## New in 1.17: key system, HUD editor, configs

### Key system (only people with a key can use Nyx)
The signing keys are already set up and built into the client. **You never need to rebuild for new keys:**
1. Build the client once as usual (`build.bat`) and give people that jar.
2. Whenever someone needs a key, run `keygen\keygen.bat` and choose **[1] Make a new key**. Enter a name, a duration (`30m`, `12h`, `7d`, `2w`, `3mo`, `1y`, `lifetime`) and optionally the person's HWID. The key is copied to your clipboard (and logged in `issued_keys.csv`). Send it to them, and they paste it on the lock screen. Done.
- A rebuild is only needed after **revoking** a key, or if you delete `keygen\keys\` to make new signing keys.
- Without a key, the client shows a lock screen instead of the main menu. Every module stays off, and "Play without Nyx" gives plain Minecraft.
- When a key runs out mid-game, everything switches off. Your saved setup is kept for the next key.
- HWID lock: the person sends you the HWID from their lock screen ("Copy HWID") or from `.license hwid`. A key made with it only works on that PC.
- Revoke: choose `[3]` in keygen.bat, rebuild, then send the new jar.
- Keys are Ed25519-signed. The jar only has the public key, so nobody can make keys from it.
- **Never share `keygen\keys\private.key`**, and don't send anyone the project folder with it inside.
- Commands: `.license` (status), `.license <key>`, `.license hwid`, `.license remove`.

### HUD editor
Open it with the **HUD Editor** button in the ClickGUI (bottom left), with `.hud`, or by binding the **HUDEditor** module to a key.
- Drag elements to move them. They snap to screen edges, the center and other elements, with guide lines. Hold Shift to place freely.
- Mouse wheel or the corner handle scales an element (50-300%).
- Right click or double click resets an element. R or Delete resets the selected one.
- Arrow keys nudge (Shift = 10px), and Ctrl+Z undoes.
- The **Elements** menu turns HUD parts on and off. TargetHUD shows a preview card while the editor is open.
- Works for Watermark, ArrayList, Info lines and every HUD module. The layout is saved in the config and in profiles.

### Configs
- The **Configs** button in the ClickGUI (or `.configs`) opens a manager. Save new configs, then Load, Update or Delete them. Delete asks for confirmation.
- Built-in presets: **PvP**, **Visuals**, **Survival**, **Minimal** (also `.preset <name>`). Presets keep your keybinds.

## New in 1.16: "make it cooler" update
- **ClickGUI animations**: panels drop in one after another with a springy overshoot and fly out on close. Optional animated **Aurora + Stars** background and **click ripples** (ClickGUI > Open Animation / Background FX / Click Ripples).
- **Animated ArrayList**: modules slide in from the right when enabled, slide out and the list collapses smoothly when disabled.
- **Notifications** (Client): glass toasts with a status dot and a draining timer bar on every module toggle. Position, duration and max count are configurable.
- **HitSparks**: spark needles, a shockwave ring and a four-point impact flash on hits. Crits get a bigger golden version, and there is a crits-only option.
- **GlowOrbs**: glowing orbs that spill out on hits, with a fountain on kills. They bounce on blocks with adjustable bounciness.
- **ChatBubbles**: glass speech bubbles that pop in above players who chat, then float and fade.
- **SlashTrails**: a glowing crescent ribbon sweeps in front of you on each swing. Styles: Crescent, Double, Thin. Every other swing goes the other way.
- **PotionHUD**: draining duration bars under each effect.
- **Config profiles**: `.profile save <name>`, `.profile load <name>`, `.profile delete <name>` and `.profile list`. Profiles are stored in `config/nyx/profiles/`.
- Particle engine: per-particle `bounce`.

## Client
- Panic *(new in 1.7)* – one key to turn every module off
- MainMenu *(new in 1.9, on by default)* – Nyx main menu (animated background with stars and glowing orbs, big NYX logo, animated buttons, "Vanilla Menu" button to switch back for the session), Nyx loading screen with progress bar at startup and on resource reloads, and the same background behind the world list, server list, options, connecting and world loading screens. Each part has its own toggle

## Chat commands (1.6)
Typed in chat, never sent to the server:
`.help` · `.friend add|remove|list <name>` · `.wp add <name> [x y z]` · `.wp remove <name>` · `.wp list` · `.wp clear` · `.region set <number|here> <region>` · `.region get [number]` · `.region list` · `.region reload` · `.toggle <module>` · `.autotext add|remove|list <key> <message>`

## GUI customization (1.6, improved in 1.9)
All in the **ClickGUI** module: **Theme Preset** *(1.10: Nyx, Midnight, Sakura, Ocean, Forest, Ember, Mono, Candy, Aurora – or Custom)*, Accent Mode (Static / Rainbow / Gradient / Pulse), Accent + Accent 2, color speed, rainbow saturation, panel and header colors, opacity, panel width, row height, header style (Dark / Filled / Gradient), enabled style (Fill / Bar / Text / Full), left/center text, outlines, text shadow, header counts, dim amount, search bar on/off, and **Reset Layout**.

*1.9:* long names no longer overlap or get cut off: text first shrinks a little (**Min Text Scale**), and if it still doesn't fit it's clipped at the edge and **scrolls while you hover it** (**Scroll Long Text**). The tooltip always shows the **full name** in the accent color, the description wrapped over several lines (**Tooltip Width**), and for modules also on/off, the bind and the mouse controls. Default panel width is now 132 (old configs keep their width – raise **Panel Width** if you still had 116).

All 3D overlays (ESP, waypoints, finders, cosmetics...) now also work in third person.

## Adding a module
```java
public class MyModule extends Module {
    private final NumberSetting speed = add(new NumberSetting("Speed", "How fast", 1, 0, 5, 0.1));
    public MyModule() { super("MyModule", "Does a thing", Category.MOVEMENT); }
    @Override public void onTick() { /* runs every tick while enabled, player/world are non-null */ }
}
```
Register it in `ModuleManager.init()`. It shows up in the GUI and config automatically.

Extra hooks (override in your module):
- `onPreAttack(Entity target)` – runs right before *any* attack this client sends (you, TriggerBot, AutoClicker...). Slot changes here are used for that hit.
- `onFrame(float tickDelta)` – runs every frame, for smooth stuff like rotations.

## Performance notes
- Module ticks use index loops (no iterator garbage), keybinds are polled once per tick with edge detection
- ESP uses the vanilla outline pass (only a boolean + color hook per entity, no extra render passes)
- Enabled-module list is cached and only rebuilt on toggle
- GUI skips the vanilla background blur; animations are frame-rate independent
- Fullbright uses client-side night vision instead of lightmap hacks
