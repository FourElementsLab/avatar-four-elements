# Changelog

## [3.2.2-beta] — Mixin Animations, Meditation, 3D Visuals & Balance
- **Player Mixin Animations & Meditation:**
  - Added `PlayerModelMixin` + `avatarmod.mixins.json` (registered via `[[mixins]]` in `neoforge.mods.toml`) and expanded `BendingAnimationHandler` for full procedural player bending and meditation animations.
  - Added meditation sync packets (`PacketCMeditate`, `PacketSMeditate`) and updated `SpiritProjectionHandler`, `SpiritProjectionClientHandler`, `RenderSpiritBody`, and `SpiritCutsceneHandler`.
- **3D Visuals & Renderers:**
  - Overhauled `RenderAvatarSphere`, `RenderWaterArc`, `RenderWaterWhip`, `RenderWaterBubble`, `RenderWaterCannon`, `RenderWave`, `RenderCloudburst`, `RenderAirGust`, and added shared 3D helpers in `RenderUtils`.
  - Updated entity textures (`air-bubble.png`, `wave.png`) and added mastery-based visual scaling (`AvatarPlayerTick.getMasteryVisualScale`) across core elemental abilities.
- **UI & Gameplay Polish:**
  - Upgraded `SkillsGui` with centered card-snapping carousel, clean scissor clipping, and smooth scrolling.
  - Updated `AvatarUiRenderer` shield HUD (including `∞` indicator for unbreakable Air Bubble tier).
  - Rebalanced Chi regeneration and capacity in `ConfigChi` (`regenPerSecond: 0.50`, `availablePerSecond: 1.5`, `maxAvailableChi: 15.0`) and refined `Cloudburst`, `Water Arc`, `Water Whip`, `Fireball`, `Floating Block`, and `Lightning Spear` behaviors.

## [3.2.0-beta] — Avatar: Four Elements (NeoForge 1.21.1)

### Rebranding & Metadata
- Renamed mod to **Avatar: Four Elements** (`Unofficial Avatar bending mod for NeoForge 1.21.1 — four elements, sub-elements, Avatar State, celestial events, mounts, and 3D gliders.`).
- Updated project banner (`docs/banner.jpg`), `neoforge.mods.toml`, `pack.mcmeta`, and `README.md`.

### Major New Features
- **Spirit Realm Dimension & Cutscenes (`avatarmod:spirit_realm`):**
  - 4 Avatar progression cutscenes: First Awakening (Roku), Altar Meditation (27s), Controlled Mastery (12 Past Avatars diagonal lineup), and Cycle Shattered.
  - Custom golden/slate-blue spherical fog, clean cinematic HUD hiding, and fade transitions.
  - **Localized Spirit Voiceovers in 7 languages** (`en`, `uk`, `ru`, `es_*`, `fr`, `pl`, `pt`) — 52 streamed `.ogg` clips.
- **Agni Kai 1v1 Duels:**
  - Challenge players via `/agnikai <player>`, `/avatar duel <player>`, or right-clicking with the craftable **Agni Kai Seal**.
  - Rotating 13-block twin-fire-color arena ring matching both duelists' `FireKarma` colors, 3-second countdown, strict 1v1 isolation, fair non-lethal finish, and bending XP rewards.
  - Balanced fire resistance during Fire vs Fire Agni Kai duels.
- **Temporary Battle Scars:**
  - Fire, earth, water/ice, and mud-trap attacks leave temporary visual scars (`SCORCH`, `CRACK`, `FROST`, `MUD`) that restore automatically after 5–10 seconds.
  - Built-in block whitelist, anti-dupe protection, and automatic rollback on chunk unload / server shutdown.
- **Atmospheric Boss & Event Audio:**
  - 6 custom musical stingers for Azula, Hama, Combustion Man, Agni Kai, Sozin's Comet, and Solar Eclipse with per-boss and global cooldowns.
- **Active 3D Water Whip & Vine Whip:**
  - New standalone **Water Whip** ability (`water_whip`) with 4-charge active mode (LMB wide cleave, Shift+LMB pull lash, clean toggle-off) and 3D rendered `EntityWaterWhip` / `EntityVineWhip`.
- **Elemental Resonance & Onboarding:**
  - Organic multi-element progression through survival gameplay (with canonical opposite-element scaling and Hardcore Canon toggle).
  - Non-intrusive one-time action-bar onboarding hints persisted per player UUID.
- **Custom Bending Animations:**
  - Added `BendingAnimationHandler` and `BenderHumanModel` for players, NPC benders, and bosses.

### Visual Overhaul & Polish
- Redesigned 250+ particle textures (lightning, fire, scorch, snow, sparkle, vine, water, air clouds & ribbons).
- Added 112 new glowing scroll models and textures across tiers 1–7 for all elements and sub-elements.
- Updated all 63 radial ability icons, all 16 radial segments, skill menu cards, mob textures (benders, Flying Bison, Ostrich Horse, Otter Penguin), 3D glider model, and GUI elements.

### Balance, Recipes & Compatibility
- Balanced hunger drain across abilities (`Math.min(0.90F, raw * 0.22F)`).
- Improved responsiveness for mid-air `Air Jump`, client-server synced `Wall-Jump`, `Air Bubble` (including Spirit Projection body protection), `Earth Wall`, `Water Skate`, `Combustion`, and `Earth Ravine`.
- Cleaned up crafting recipes and added optional **JEI** integration (`compileOnly` API).
- Updated all 11 language files (`en_us`, `uk_ua`, `ru_ru`, `pl_pl`, `fr_fr`, `pt_br`, `es_es`, `es_mx`, `es_ar`, `es_uy`, `es_ve`).
