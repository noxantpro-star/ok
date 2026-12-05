# Cataclysm (Fabric 1.21.1)

Spectacular disasters with fully custom client-side rendering (procedural textures, own core shader, flipbook fire/smoke,
bloom, color grading, sounds, camera shake). **Install the mod on both client and server** (+ Fabric API).

## Cataclysm Wand
`/cataclysm wand` (or Creative > Tools & Utilities). Right-click to open the custom menu:
pick a power level (I-V), then click a disaster. Also has STOP ALL and a block-damage toggle. Operators only (level 2).

## Commands (operators)
`/cataclysm <meteor|tsunami|hurricane|nuke|earthquake|meltdown> [level 1-5] [x y z]`
`/cataclysm stop` | `/cataclysm destruction <true|false>` | `/cataclysm particles <true|false>` | `/cataclysm wand`
(`/catastrophe` still works as an alias.) Without coordinates the block you look at is used; the tsunami starts in front of you and rolls toward you.

## Your own textures
Drop PNGs into `src/main/resources/assets/catastrophes/textures/fx/`: `firea.png` / `smokea.png` (4x4 atlas = 16 frames),
`glow.png`, `beam.png`, `ring.png`, `rays.png`, `wave.png`, `storm.png`, `cloudt.png`. They replace the generated ones.

## Build
GitHub Actions with JDK 25 (see workflow) or `./gradlew build`. Use the jar without `-sources`.
