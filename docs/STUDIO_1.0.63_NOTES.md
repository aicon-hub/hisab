# Hisab 1.0.63-pro notes

Built from studio-redesign, versionCode 86, versionName 1.0.63-pro, signed with the release key (cert SHA-256 1a2f0b28...).

## What this build is
The liquid glass system is removed from the app, not switched off. There is no glass surface, no page snapshot, no blur and no shader left anywhere in the code.

## Removed
- `Glass.java`: the smoked-glass Panel drawable, the tracked-view page snapshot, the PANEL_LENS AGSL lens shader, the sampling watchdog, the repaint checksum and the rim geometry helpers.
- `Frost.java`: snapshot capture, software stack blur, FrostView, LensView and the LENS AGSL shader.
- The gooey-merge AGSL shader that drew the count stepper, the copy pill and the slide-to-confirm capsule as merged circles.
- MainActivity: pageTick, frostTick, dock frost, sheet capture, the frost views and the hidden diagnostics line.
- Settings: the Liquid glass look switch, the Glass detail Full/Simple row and the Version-tap-5x diagnostics toggle.
- L2 and L3 glass strings, and the four glass test classes.

## What replaced it
- `Ui.card(radius)`: solid surface with one hairline border. `Ui.solid(radius, colour)`: flat fill for accent surfaces. `Ui.capsule(radius)` for bars and pills.
- `Ui.Wash`: the page backdrop with its soft colour washes, kept because it is the app's palette. Themes, accents, per-theme colours, fonts and text size are untouched.
- Cards keep a soft elevation, so the flat design still has depth.
- `Ui.Blobs`: plain solid circles where the gooey merge used to be, for the stepper, the copy pill and the slide-to-confirm capsule.
- `Motion.java` now also holds the spring and the per-frame clock the custom controls run on.

## Tests
57 classes, 430 tests, 0 failures. The 44 tests in the four deleted glass classes went with the code they covered.

## Deliberate consequence
The gooey merge on those three controls was part of the same liquid family, so it is gone too and they draw plain shapes. If a plain-but-live version of those is wanted later, that is a separate small job.
