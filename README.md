# Things & Spells

**Things & Spells** is an experimental addon for **Iron's Spells 'n Spellbooks**, built for Minecraft 1.21.1 on NeoForge.

The project is intended to serve as a shared **core mod for a personal modpack**. It is a place for custom spells, magical effects, experimental mechanics, gameplay tweaks, and other ideas that do not necessarily belong in a standalone content mod.

This is an actively evolving project. Features, balance, and implementation details may change at any time.

## Current content

### Spells

The following spells are currently registered in the mod:

| Spell | School / theme | Description |
|---|---|---|
| Blazing Smite | Holy | A fire-themed variation of Smite. |
| Entangling Smite | Holy | A smite spell focused on entangling its target. |
| Holy Light | Holy | Holy damage against undead targets. |
| Priest Luminary | Holy | A light-based utility spell. |
| Blood Ignite | Blood | Creates expanding waves of bloodfire. |
| Nature Growth | Nature | Sends out waves that trigger plant growth. |
| Frog Transformation | Nature | Transforms a targeted creature into a frog. |
| Nature Weather | Nature | Changes the weather, with behavior affected by sneaking. |

### Other systems

- **Tectonic Leap** — a custom beneficial effect and its associated jump, impact, and explosion mechanics.
- **Spell task scheduler** — runs delayed server-side actions used by spells with expanding waves.
- **Shared spell utilities** — helpers for targeting entities and spawning spell visuals.
- **Mixin support** — currently used by the Tectonic Leap mechanics.

## Project structure

Java code is organized by responsibility:

- `client/` — client-only setup.
- `handler/` — event handlers and gameplay systems.
- `mixin/` — Minecraft mixins.
- `registry/` — registration of spells and effects.
- `spell/blood/`, `spell/holy/`, `spell/nature/` — spells grouped by school or theme.
- `util/` — reusable helpers shared by spells and handlers.

Resources such as spell icons, effect textures, translations, and mixin configuration remain in `src/main/resources`.

## Development

- Minecraft: **1.21.1**
- Mod loader: **NeoForge 21.1.268**
- Java: **21**
- Required mod: **Iron's Spells 'n Spellbooks**

Build the project with:

```bash
./gradlew build
```

On Windows:

```bat
gradlew.bat build
```

Spell icons are currently placeholders and can be replaced while keeping their existing filenames. Translations are stored in `assets/thingsandspells/lang/`.

## Disclaimer

Things & Spells is a personal experimental project and is not affiliated with or endorsed by the developers of Iron's Spells 'n Spellbooks.
