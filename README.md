<p align="center">
  <img src="docs/banner.jpg" alt="Avatar: Four Elements" width="100%" />
</p>

<h1 align="center">Avatar: Four Elements (NeoForge 1.21.1)</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-brightgreen?style=flat-square" alt="Minecraft 1.21.1" />
  <img src="https://img.shields.io/badge/Loader-NeoForge%2021.1%2B-orange?style=flat-square" alt="NeoForge 21.1+" />
  <img src="https://img.shields.io/badge/Java-21-blue?style=flat-square" alt="Java 21" />
  <img src="https://img.shields.io/badge/License-GPL--3.0--only-red?style=flat-square" alt="License GPL-3.0-only" />
</p>

Unofficial Avatar bending mod for **NeoForge 1.21.1** — four elements, sub-elements, Avatar State, celestial events, mounts, and 3D gliders. Master the four classical elements — **Air, Water, Earth, and Fire** — along with specialized sub-elements, mystical creatures, gliders, celestial events, and the Avatar State.

---

## Features

- **Core Elements & Sub-Elements**
  - **Airbending** + *Spiritbending* (Flight, Spirit Projection, Spirit Sense, Suffocate)
  - **Waterbending** + *Icebending*, *Plantbending*, & *Bloodbending* (including active 3D Water Whip & Vine Whip)
  - **Earthbending** + *Sandbending*, *Lavabending*, & *Metalbending*
  - **Firebending** + *Lightningbending* & *Combustionbending*
  - **Energybending** (Lion Turtle Altar unlock cinematic & Avatar State progression)
- **Skill Progression, Animations & Controls**
  - Radial ability menu, Chi resource management, ability XP & upgrade branches, glowing tiered Bending Scrolls (tiers 1–7), and optional **JEI** integration.
  - **Elemental Resonance** organic multi-element unlocking (plus optional Hardcore Canon mode).
  - Custom bending animations for players, NPC benders, and bosses; onboarding action-bar hints; dedicated Skills GUI and in-game Bending Guide.
- **Combat, Combos & Multiplayer**
  - **6 Cross-Element Combos:** Steam Cloud, Chain Shock, Fire Tornado, Earth Shrapnel, Metal Overload, and Ice Shrapnel.
  - **Agni Kai 1v1 Duels:** ceremonial twin-fire-color arena (`/agnikai <player>`, `/avatar duel <player>`, or Agni Kai Seal) with fair non-lethal finish and XP rewards.
  - **Temporary Battle Scars:** scorch, crack, frost, and mud scars that auto-restore after 5–10 seconds with anti-dupe and chunk-unload safety.
- **Spirit Realm & Atmospheric Audio**
  - Dedicated `avatarmod:spirit_realm` dimension with 4 cinematic Avatar progression cutscenes and **localized voiceovers in 7 languages** (`en`, `uk`, `ru`, `es`, `fr`, `pl`, `pt`), plus 11 UI localizations.
  - Atmospheric musical stingers for canonical bosses (Azula, Hama, Combustion Man) and world events (Sozin's Comet, Solar Eclipse, Agni Kai).
- **Creatures & Gear**
  - **Flying Bison** (tameable, rideable, flying mount with 4 saddle tiers, 4 armor tiers, and chest inventory)
  - **Ostrich Horse** (tameable mount with 3 equipment tiers and saddlebag storage)
  - **Otter Penguin** (rideable sledding & swimming companion)
  - **Elemental Benders & Bosses** (Airbenders, Waterbenders, Earthbenders, Firebenders, plus Azula, Hama, and Combustion Man with dedicated arenas)
  - **3D Airbender Gliders** with custom flight physics and rendering.
- **World & Celestial Events**
  - Dynamic celestial phenomena (Sozin's Comet, Full Moon, Solar & Lunar Eclipses) with custom sky visuals, HUD indicators, and elemental power modifiers.
  - Custom worldgen structures, including the Lion Turtle Altar and boss arenas.

---

## Requirements

- **Minecraft:** `1.21.1`
- **Mod Loader:** `NeoForge 21.1.0` or newer
- **Java:** `Java 21` (required by Minecraft 1.21.1 / NeoForge)

---

## Building from Source

1. Clone this repository:
   ```bash
   git clone https://github.com/FourElementsLab/avatar-four-elements.git
   cd avatar-four-elements
   ```
2. Build the mod JAR using the included Gradle Wrapper:
   - **Windows (PowerShell / CMD):**
     ```powershell
     .\gradlew.bat build
     ```
   - **Linux / macOS:**
     ```bash
     ./gradlew build
     ```
3. The compiled mod JAR will be located in `build/libs/` (e.g., `avatarmod-3.2.2-beta.jar`).

---

## Credits & License

- **Original Mod Authors:** CrowsOfWar, FavouriteDragon (*Avatar Mod 2*)
- **License:** This project is licensed under the **GNU General Public License v3.0** (`GPL-3.0-only`). See the [LICENSE](LICENSE) file for the full text.

---

## Disclaimer

This is an **unofficial, non-commercial fan-made project** created for Minecraft. It is not affiliated with, endorsed by, or associated with Nickelodeon, ViacomCBS / Paramount Global, Avatar Studios, Michael Dante DiMartino, Bryan Konietzko, or Mojang Studios / Microsoft.
