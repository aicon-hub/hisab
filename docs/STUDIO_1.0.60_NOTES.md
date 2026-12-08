# 1.0.60-pro: real glass surfaces

Why: Salman compared 1.0.59 against the liquid glass reel (DghuhtEvqoZ) and a YouTube
Music recording. The reel's glass is defined by surface shading (thickness, specular
rim, coloured glass, depth), not only by backdrop blur. 1.0.59 had the blur but left
every surface flat.

What changed:
- Glass.Panel v2: multi-stop body (light top to darker bottom), top sheen band, inner
  bottom shade, 3-stop specular rim (hot top, fading sides), top hairline. Tinted
  panels glow with their own colour on the rim.
- Accent glass everywhere a flat accent fill was: mic core, icon badges, dock plus,
  active dock capsule, quick-add Add pill, segment selection, calendar day, hero cards
  (Net worth, People, Subscriptions, Wishlist, Income sources).
- Dock: the selection capsule is now a view that slides (spring, 280 ms) from its
  previous on-screen position to the new tab. frostHost places it exactly at layout,
  so the first frame is correct even before animation. Reduce motion: placed directly.
- Frost surfaces (dock, sheets): same sheen band, bottom shade and stronger rim on
  top of the snapshot. Lens shader: 25 taps (was 9), radius 30 (was 26).
- AiPill and the Type-it bar and small home cards draw the glass body too.
- Dark neutral panels are more translucent so the accent glow behind reads through.

- Page sampling (the 4:29 PM bar): every Panel samples Glass.pageSnap, a quarter-scale
  snapshot of the visible page refreshed on the preDraw clock. API 33+ draws it through
  an AGSL lens: blur, radial edge bend, faint chromatic fringe. API 26-32 draws the
  stack-blurred copy without bend. Tracked surfaces: cards, pills, buttons, badges,
  the Type-it bar, the dock capsule.
- Backdrop: staggered lime, sky and peach blobs so colour varies at card scale in both
  themes. Technique follows Kyant0/backdrop (Apache-2.0) as used in BitChord; Hisab is
  all View/Canvas, so no code was copied and there is no licence exposure.

Not in this build: gooey smin morphing (reel's liquid merge/split), dock size morph
(mini player merging into nav). Next build.

Tests: GlassPanelTest (5, pixel checks on a software canvas: thickness gradient,
accent rim hue, dark translucency, hot top hairline). Full suite: see AUDIT.md.
