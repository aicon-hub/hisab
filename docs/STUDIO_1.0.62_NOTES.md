# Hisab 1.0.62-pro notes

Built from studio-redesign, commit after 2765752, versionCode 85, versionName 1.0.62-pro, signed with the release key (cert SHA-256 1a2f0b28...).

## What this build is
A fix build, not a feature build. It repairs the liquid glass that 1.0.60 and 1.0.61 shipped broken on his phone.

## The two real bugs
1. Recursive sampling. `Frost.snapshot(tabHost, ...)` captured the page host, and the glass panels are children of that host. Each panel draws the previous frame's snapshot as its own background, so every 50 ms tick copied glass into glass. On a phone this compounds into smeared blocks, drifting ghost text and colour noise. Off-device it cannot happen: there is no previous snapshot during a single draw. Fixed with `Glass.capturing`: every glass surface draws nothing while the snapshot pass runs.
2. The fringe was not at the rim. Both lens shaders used `smoothstep(0.18, 0.55, length(uv - 0.5))` as the fringe mask. On a wide short surface that value is already near 1 only 18 percent from the centre line, so red and blue split across most of the Type-it bar and the dock. Replaced with the rounded-rect signed distance field in pixels: `Glass.rimNear` (Java, unit-tested) and the same formula in `Glass.Panel.PANEL_LENS` and `Frost.LENS`. The band is `Glass.rimBand`: 7 dp, capped at a fifth of the surface's short side, so a thin bar keeps a clean middle.

## Supporting changes
- Page snapshot downscale 2 (was 4), dock and sheet 4 (was 8); blur 6 and 4 to match, so the sampled image is not blocky when stretched back.
- Blur only when the sparse page checksum changed; repaint only when it changed. Cuts idle cost and stops the churn.
- Snapshot failures logged (`HisabGlass`) and counted by the sampling watchdog; three failures drop the app to the flat 1.0.59 look.
- Dark mode strong panels less opaque, so the discs read as glass instead of solid dark discs.

## Tests
Full suite 61 classes, 474 tests, 0 failures. Three new glass tests:
- glassDrawsNothingWhileTheSnapshotIsTaken: a panel draws nothing while a capture runs.
- rimBandKeepsTheFringeAtTheEdge: on a 600x60 bar the middle stays clean, the rim is lit, and the fringe covers far less area than the old centre-normalised mask did.
- lensShadersMaskByDistanceFromTheRim: both shader sources carry the distance-field form and no longer carry the old mask.

## Still only the phone can show
The AGSL path never runs under Robolectric. What the tests prove is the capture rule, the geometry of the rim band, and that the shader sources no longer contain the buggy mask. What only his phone shows is the actual on-GPU result. If anything is still wrong, the hidden diagnostics line (Settings > About, tap Version 5 times) reports which path the phone took and whether sampling is failing.
