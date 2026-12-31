# CART3R CLIENT — Minecraft 1.21.1 / Fabric

A client-side utility mod prototype with a Sponge Schematic v2/v3 loader and a conservative placement assistant.

## Requirements
- Minecraft Java 1.21.1
- Java 21 JDK
- Fabric Loader 0.16.5+
- Fabric API 0.102.1+1.21.1
- Gradle 8.8+ (or import with IntelliJ IDEA)

## Build
```bash
gradle build
```
The jar is created in `build/libs/`.

## Install
Copy `build/libs/cart3r-client-0.1.0.jar` into `.minecraft/mods/` alongside Fabric API.

## Use
1. Start Minecraft with Fabric 1.21.1.
2. Put a Sponge `.schem` file under `.minecraft/schematics/` (or use an absolute path).
3. Press Right Shift to open the client panel.
4. Enter the schematic path, load it, then Start/Resume.
5. Press B to pause/resume the builder.

## Current implementation scope
- Sponge Schematic v2/v3 palette + varint BlockData reader.
- Vanilla block identifiers and property states such as slab `type`, stair `facing`, `half`, `waterlogged`.
- Dependency phases: foundations/solids, attachables, gravity blocks, fluids.
- Hotbar item lookup and normal interaction-based placement.
- Build progress, pause/resume, missing-item and unsupported-placement feedback.

## Important limitations (0.1.0)
- This is a source prototype, not a tested release binary.
- The reader currently expects gzip-compressed Sponge `.schem` NBT. Legacy MCEdit `.schematic` is not implemented.
- Sponge `BlockEntities` (containers, signs, banners, command blocks), entities and biomes are not applied.
- Fluids are deliberately last, but bucket placement is not yet fully specialized: water/lava bucket selection and source placement need a dedicated fluid handler.
- Complex blocks requiring orientation/support (doors, beds, redstone, rails, multi-blocks) may need manual correction.
- Placement uses normal server-authoritative interactions. It does not bypass permissions, reach, cooldowns or anti-cheat. Use only in singleplayer or servers that permit the mod.
- Test in a backup world first. Server plugins may reject automated placement.

## Next engineering milestones
1. Add dedicated bucket/fluid placement (water/lava) and source-flow ordering.
2. Add a world-rendered hologram preview and rotation/mirror controls.
3. Add inventory refill from player inventory and container support where permitted.
4. Improve support-graph planning for wall-mounted, redstone and multi-block states.
5. Add configurable rate limits and a dry-run report.
