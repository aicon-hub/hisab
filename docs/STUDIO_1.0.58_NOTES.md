# Hisab Studio - 1.0.58 test build

Test build on the `studio-redesign` branch. App ID `in.aicon.hisab.pro`, version code 81, version name `1.0.58-pro`. Installs in place over earlier 1.0.x release-key builds. Keep an encrypted backup first (Settings > Your data > Encrypted backup).

Everything stays on the phone. No server, no account, no ads, no tracking, GPL-3.0.

## Why

Salman tried 1.0.56/1.0.57 on Android 15 and reported: "no liquid glass theme, a fake liquid glass effect." He was right: Glass.Panel filled at 80%/60% opacity over a flat background, so cards read as shiny solid cards, and the dock was a plain solid pill. Nothing behind the glass was ever blurred.

## What changed

**Real frost, four tiers (Frost.java, new)**
- A live snapshot of whatever is behind a glass surface is taken at 1/8 resolution and refreshed at most 20 times a second, hooked to the draw clock (scrolling, typing, page changes all keep it live).
- Android 13+: an AGSL RuntimeShader (Frost.LENS) does a 9-tap blur plus a refraction bend that grows towards the rim, so content looks magnified through the glass edge. If the shader fails to compile on a device, the plain snapshot is used.
- Android 12 (API 31-32): RenderEffect blur on the same snapshot.
- Android 8-11: software stack blur (Frost.stackBlur, two-pass sliding-window box blur).
- Low-memory phones, or the liquid glass look switch off: no frost, flat translucent glass. No live capture runs there.

**Dock (MainActivity.buildDock)**
- The dock is now a FrameLayout with a Glass.FrostView under the button row, a rounded outline and clip, so it frosts what scrolls behind it with a specular top hairline. With glass off it keeps the old solid outline pill.

**Sheets (MainActivity.open)**
- Bottom sheets get a FrostView (top corners) that frosts the page or layer behind them, captured when the sheet opens and after each rebuild.

**Cards and buttons (Glass.Panel, Ui.card)**
- Neutral panel fill alpha drops from 0xCC/0x99 to 0x8C/0x55 (dark) so the backdrop shows through; tinted panels drop to 0xE0/0xB8 and 0xB8/0x8C.
- Panel gains getOutline (rounded), and glass cards get 5dp elevation: a soft depth shadow.

## Tests

447 + 9 = 456 checks: new FrostTest (9): tier mapping by API/low-RAM/switch, stack blur leaves uniform fields untouched, smooths a sharp edge, radius 0 no-op, glass fills stay translucent, snapshot shows the content behind, dock gets a frost view, glass cards cast a shadow and use the panel. LiquidGlassTest (18) still green. Test data is synthetic.

## Not verified

The AGSL lens path cannot run in JVM tests; the look on a real Android 13+ phone is checked by Salman's phone test (docs/PHONE-TEST-1.0.58.md). RenderEffect (Android 12) and the software tier (8-11) likewise have no device check. During very fast scrolling the frost trails the content by a frame or two. Sheets frost a snapshot taken when they open; content that changes behind an open sheet re-captures on the next rebuild only. Refraction is a shader approximation of light bending, not physical optics.
