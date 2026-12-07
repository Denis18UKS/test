# TRASkin 1.0.6 — experimental
Fabric 1.20.1 (Java 17, Fabric API) / NeoForge 1.21.1 (Java 21). Install matching JAR on every client and server. No Iris or OptiFine required; shader-pack compatibility is not verified.
Place 64x64 PNG skin files in server working directory traskins/. Names ending _slim select Alex, _wide select Steve; otherwise retain the account's original model. Commands require permission level 2:
- /traskin <skin> [player|selector] (without .png, TAB supported; omitted target means self)
- /traskin reset [player|selector], /traskin list, /traskin reload
- Skin filenames reset.png, reload.png and list.png are reserved; rename these files before use.
World-specific assignments persist in traskin.properties; missing or invalid files are skipped on restart. The client never reads arbitrary server paths. No vanilla particles are used.
The GPU shader blends old/new skins in an animated player-local 3D height wave and adds procedural cyan/gold emissive arcs. First person uses the same shader. A separate depth-tested 3D lightning ribbon pass with layered glow surrounds the moving wave. This version does not implement a full-scene bloom framebuffer; visual/runtime testing is still required. Shader packs can interfere.
Edit config/traskin.json on server then /traskin reload. Duration milliseconds (500–5000), glow, electric, gold (0–1), direction up/down/center, soundEnabled true/false. Sound uses the built-in beacon activation sound.
CI builds independently on branch push. Sources are packaged with resources.

## 1.0.1
Player-local height plane from root pose inverse, explicit depth state, exact atlas texel fetch, premultiplied cutout interpolation, separate first-person render plane, per-pass buffer flush and previous custom skin preservation. Requires in-game visual regression testing.

## 1.0.2
First-person base arm and sleeve now use the same persistent custom texture as third-person rendering, even outside the active shader pass. Commands support `/traskin <skin> [player|selector]` and the legacy `/traskin <player|selector> <skin>`. `/traskin <skin>` and `/traskin reset` target the executing player. Explicit selectors resolve ambiguous names; skin-first has priority if both interpretations are valid. Console requires a target. TAB suggestions include skin names and native player/selector suggestions. In-game verification is still required.

## 1.0.3
Removed target-first and automatic name/order detection. Native Brigadier command tree: skin word with server skin suggestions, followed by optional native player selector. No target means executing player only; console must specify a target. Unknown skins fail without changing assignments. No rendering, shader, networking or persistence changes.

## 1.0.4
Optional client effects extension API. Base behavior and wire protocol remain unchanged without an installed extension. See EFFECTS.md. Client profiles are local only; server command syntax remains skin-first.

## 1.0.5
Client extension style range expanded to 0–25. No changes to packets, commands, skin storage or server behavior. Effects 1.1.0 needs this client version.

## 1.0.6
Client extension range 0–41 for Effects 1.2.0. Network protocol, server commands and storage unchanged.

## 1.0.7
Client extension range 0–65 for Effects 1.3.0. Network packets, commands and server behavior unchanged.

## Fabric 1.0.8
Optional profile resolution for Effects 1.4.0; separate synchronized effect channel with legacy fallback. Existing skin files and assignments unchanged. NeoForge release remains 1.0.7.
