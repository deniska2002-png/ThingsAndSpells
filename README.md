# Things & Spells

Minecraft 1.21.1 / NeoForge 21.1.268 addon for Iron's Spells 'n Spellbooks.

## Added KubeJS spell ports

- Blood Ignite (`blood_ignite`) — expanding bloodfire rings at the targeted block.
- Nature Growth (`nature_growth`) — expanding growth waves around the caster.
- Holy Light (`holy_light`) — damages qualifying undead in an area.
- Frog Transformation (`frog_transformation`) — transforms a targeted creature, with the original special cases.
- Nature's Will (`nature_weather`) — rain normally, clear weather while sneaking.
- Priest Luminary (`priest_luminary`) — toggles Glowing and optional Dwarf's Tyranny Guiding Glow.

Spell icons are placeholders in `assets/thingsandspells/textures/gui/spell_icons/`.
Replace the PNG files with final artwork while keeping the filenames.

Translations are in `assets/thingsandspells/lang/en_us.json` and `ru_ru.json`.

## Notes

- The expanding spell waves are scheduled server-side in `SpellTaskHandler`.
- Nature Growth uses the vanilla bonemeal growth hook, as in the original script.
- Guiding Glow is optional: Priest Luminary still grants vanilla Glowing if Dwarf's Tyranny is absent.
- Build with Java 21 using `gradlew build`.
