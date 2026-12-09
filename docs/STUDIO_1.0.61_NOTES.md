# 1.0.61-pro: repair the glass

Why: Salman's 9 Dec video of 1.0.60 (light theme, Android 15) showed rainbow,
blocky, colour-split ghost text inside every glass surface and a washed-out dock.
His verdict: liquid fully broken.

Root causes, from the video plus code reading:
- Both lens shaders replaced the red and blue channels with single UNSHARPED
  samples at every pixel, not only at the rim: the whole centre of each panel
  showed half-sharp text with a colour split. Off-device renders sample only
  smooth backdrop, so this was invisible in every shot.
- The blur was a sparse 9-tap (panels) and 25-tap (dock frost) grid over the raw
  snapshot: far too few taps for text, so words ghosted instead of smearing.
- The dock capsule sampled the page snapshot although it floats on the frost
  dock, outside the snapshot region: clamped edge rows streaked inside it.

What changed:
- Blur is now real: the page snapshot is stack-blurred once per tick and the
  panel shader single-taps that blurred copy; the dock and sheet frost blur
  their (small) snapshot the same way. No more tap grids.
- The chromatic fringe blends by the edge factor: the rim keeps a faint colour
  split, the centre keeps the blurred sample.
- The dock capsule no longer samples the page.
- Churn: reusable snapshot and blur buffers; a sparse page checksum stops the
  20-per-second invalidate of every tracked panel when nothing moved.
- Watchdog: three sampling failures (shader or snapshot) drop the whole app to
  simple mode, the proven 1.0.59 flat-glass look, instead of broken glass.
  HisabGlass logcat lines at every stage.
- Look > Glass detail: Full/Simple switch (English + Malayalam). Hidden
  diagnostics: tap Version 5 times in Settings > About for a one-line glass
  status on Home (tier, snapshot, tick cost, tracked count, failures, mode).

Tests: GlassPanelTest gains watchdog, checksum-repaint, staleness and a fringe
assertion (the last exercises the AGSL path only where a runtime can compile it;
locally it verifies the shared blurred-source property through the fallback).
Full suite: see AUDIT.md.

Still not in: reel spring physics, gooey smin morph (1.0.62 candidates).
API 26-32 remains blur-only.
