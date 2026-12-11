
## 12. Build 1.0.47 (this build only)
- Voice failure (1.0.46 item 1): FIX in tree. Manifest query for the speech service, permission-then-listen on one tap, error reason text. Tests in Voice1047Test. Phone: item 1, 3.
- Malayalam amount not converted: FIX in tree. More spellings and currency words, "Heard:" text. Test in SpokenNumberTest. Phone: item 2.
- Pie colour choice: ADDED. Phone: item 4.
- Small widgets: ADDED. Phone: item 5.
- Profile label: CHANGED. Phone: item 6.
- 1.0.46 items 2 and 3 (blank): no change this build; waiting for Salman's phrase and results.

## 13. Build 1.0.48 (this build only)
- Trash ANR with 100,000 entries: FIX in tree. Paging, bulk statements, off-main bulk actions. Tests in Trash1048Test (4). Phone: items 1 to 6.
- AI bulk delete scale: CHANGED to 500 ids per statement. Phone: item 7.

## 15. Build 1.0.50 (this build only)
- Plain "Hisab" spinner screen before the logo (Salman 2:09 PM): REMOVED. Launch screen shows while the ledger opens. Tests in Launch1050Test. Phone: items 1 to 3, 8.
- Coffee page: QR on top, UPI ID only, Copy button, QR tap opens UPI app, no amount: DONE. Tests in Launch1050Test. Phone: items 5 to 7.
- One-frame page jump and blank Look frame in the 1.0.49 video: FIX in tree (scroll restored before first draw). Test in Launch1050Test. Phone: item 4. The blank frame is NOT proven fixed: cause not isolated, the page is rebuilt in one pass now.
- Ledger open time itself (about 2.3 s on his phone): NOT changed. It now runs behind the logo.

## 14. Build 1.0.49 (this build only)
- Flicker and long load reported on 1.0.48 recordings: FIX in tree (SQL totals, single rebuild on look change). Tests in Perf1049Test. Phone: items 1 to 6.
- About showed Version 1.0.43: FIX (reads installed version). Phone: item 7.
- Store open time on a big ledger: NOT changed, now measured (About line). Phone: item 1.
- 1.0.47 items (voice, food words, Insights swipe): no new evidence from the phone yet.
- Launch screen colour name, About logo, support QR (Salman 1:16 PM): ADDED. Tests in Brand1049Test. Phone: items 8 to 10.
- Malayalam: "Over by" now translated (regex), found by the screen-text test.

## 16. Build 1.0.51 (this build only)
- UPI payment alerts via Notification access (Salman 3:00 PM, option b): ADDED, off by default. Tests in Upi1051Test (22). Phone: items 1 to 3, 10.
- All major UPI apps, generic fallback, per-app toggle and add by package (3:00 PM): ADDED. Package names are from memory and formats are invented. Phone: items 2, 5.
- Full customisation (3:02 PM): ADDED (modes, per-app account and category, ignore rules, merchant rules, window, hours, review list, custom format). Phone: items 7 to 9.
- Dedupe against SMS: ADDED, amount within a window, one to one. Phone: item 6.
- Salman's "other follow-ups": none were stated, none done.
- NOT done: credit dedupe against SMS, same payment in two accounts, any check on a real device.

## 17. Build 1.0.52 (this build only)
- Screen review requested by Salman 11:03 PM ("first detail analysis, then decide, maximum optimise"): done by reading the code of every screen and the shared view helpers. Tests in Ui1052Test (14). Of the 13 tests written first, 12 failed on the 1.0.51 code.
- Animations off: tap shrink, week card, toast, start-up fade FIXED. Phone: items 1, 2.
- Mic listening shown without motion: FIXED. Phone: item 2.
- Open screens repainted on a look or dark-mode change: FIXED in code. The 1.0.50 blank Look frame is NOT proven the same bug. Phone: items 3, 4.
- Tall sheet below the status bar: FIXED. Phone: item 5.
- Amount length, delete-hold, long text, switch rows, touch size: FIXED. Phone: items 6 to 10.
- NOT done: category not chosen in a new entry still saves as the last category without showing it selected; a sum of two big numbers can pass the limit; fonts above Large are not checked; no change to Home or Insights layout.

## 18. Build 1.0.53 (this build only)
- 1.0.52 item 1 (Reduce motion not found, Salman 6:26 AM): the switch was under Your data only and my checklist pointed to Look. FIXED: also under Look > Touch and motion. Test in Ui1052Test. Phone: item 1.
- 1.0.52 item 8 (Home buttons feel insensitive or laggy): root cause NOT proven. One likely cause FIXED: with animations off a press showed nothing; now it dims at once. Tests in Ui1052Test. Phone: items 2 to 4. Late screen draw after a tap (screen built before it draws) is NOT changed.
- Also in 1.0.53: currency picker, category move and delete by touch and hold, 107 icons, UPI hint. Tests: Ui1053Test. Phone: items 5 to 10. Not done: drag to reorder; hidden app-lock notifications.

## 19. Build 1.0.54 (this build only)
- Hisab brain (parent task 5:06 PM, from the hisab-brain agent's model): PORTED to Java, offline, optional switch (on). Used only when the chat rules fail; Confirm card kept; deletes never started. Tests: BrainParityTest (400 cases equal to Python), BrainRescueTest. Phone: items 1 to 11.
- NOT done: delete or edit rewriting, language change, categories beyond 8, any measure of load time on a phone, any real-phrasing accuracy.

## 20. Build 1.0.55 (this build only)
- Ten colour themes from Salman's palettes plus per-colour customisation and reset (parent 11:16 PM): ADDED. Default look unchanged. Tests in Palette1055Test (6). Phone: items 1 to 12.
- NOT done: no check of every screen by eye on a device; charts and pie colours unchanged; launcher icon does not follow the theme; glow styling not reproduced.

## 21. Build 1.0.58 (this build only)
- Real frosted glass after Salman's 8 Dec 5:04 AM report that 1.0.57 looked fake: live snapshot frost with GPU lens shader (API 33+), RenderEffect (31-32), software stack blur (26-30), flat glass on low-RAM or glass off: ADDED. Dock, sheets, translucent cards with depth shadow. Tests in FrostTest (9). Phone: items 1 to 8.
- NOT done: no device check of any tier (JVM cannot run AGSL or RenderEffect); frost trails fast scroll by a frame or two; sheets re-capture frost on rebuild only; refraction is a shader approximation, not optics; the 1.0.56/1.0.57 look findings Salman's phone test raises are still open.

## 1.0.59 (8 Dec 2026, hotfix)
- Fix: 1.0.58 full-screen bug on Android 13+. The lens-tier frost child (a bare View) reported the full AT_MOST spec size inside wrap-content containers, so the dock and frosted sheets grew to cover the page. Frost children now report 0 in the measure pass; a new Glass.frostHost stretches them at layout time. Frost capture failures drop back to the flat dock/sheet.
- versionCode 82, versionName 1.0.59-pro. Branch studio-redesign. main untouched.
- Full suite: 461 tests, 0 failures, 0 errors (60 classes, run chunked due to sandbox restarts; every class result XML verified).
- New tests: FrostLayoutTest (4) pins dock bounds, page visibility, sheet bounds and the wrap-pass measure contract; fails on the 1.0.58 code.

## 1.0.60-pro (versionCode 83, commit 284c6b1)
- Liquid glass per Salman's 8 Dec 4:29 PM bar: every glass surface (cards, pills, buttons, badges, Type-it bar, dock capsule, sheets) samples a live quarter-scale snapshot of the page behind it. API 33+: AGSL lens (blur, radial edge bend, faint chromatic fringe). API 26-32: software stack blur, no bend (no shader tier there). Wired via Glass.track; MainActivity.pageTick refreshes the snapshot on the preDraw clock, 50 ms throttle.
- Backdrop: staggered lime, sky and peach blobs in both themes, so the light theme has real colour behind the glass (his 4:29 PM rejection of the flat-cream light render).
- Earlier in this build: Glass.Panel v2 shading (thickness, sheen, specular rim), accent glass routing, dock sliding capsule, lens 25 taps r30.
- Fix the suite caught: the UPI log dropped a line when two alerts landed in the same millisecond (pref key was currentTimeMillis). Collision bump plus a deterministic test.
- New tests: GlassPanelTest.panelSamplesThePageBehindIt, Upi1051Test.twoAlertsInTheSameMillisecondBothReachTheLog. Suite: 467 tests, 0 failures, 0 errors, 61 classes, chunked run, XMLs banked in /tmp/res60b.
- Renders inspected in both themes (shots-1060b-*.png). JVM limit: shots sample the backdrop only, because View content with shaders cannot draw into the snapshot canvas off-device. Text bending behind glass is device-only; phone test items 11 to 13.
- NOT done: reel spring physics, gooey smin morph, dock size morph (1.0.61). No bend on API 26-32.
- Token hisab-publish-1060, repo-only (aicon-hub/hisab), Contents read/write, 7 days, created for the publish and deleted right after; only aicon-site-publisher and aicon-admin remain. Keystore and password never committed.

## 1.0.61-pro (versionCode 84)
- Salman's 9 Dec video: 1.0.60 glass fully broken on Android 15 light theme - rainbow, colour-split ghost text inside every panel, washed-out dock.
- Root causes FIXED: both lens shaders replaced r/b channels with unsharp samples at every pixel (invisible in off-device renders, which sample only smooth backdrop); the blur was a sparse 9/25-tap grid that ghosted text; the dock capsule sampled outside the snapshot region and streaked.
- Now: per-tick stack-blurred snapshot is the single sampling source for panels and dock/sheet frost; fringe blends by edge factor only at the rim; capsule untracked.
- Churn fix: reusable buffers, sparse page checksum gates repaints. Watchdog: 3 sampling failures drop to simple mode (the 1.0.59 look) app-wide; HisabGlass logcat. Look > Glass detail Full/Simple switch (EN+ML). Hidden diagnostics line (tap Version 5 times).
- New tests: watchdogDegradesAfterRepeatedFailures, unchangedSnapshotDoesNotRepaint, staleOrSimpleMeansNotLive, fringeBlendKeepsTheCentreBlurred (AGSL-gated; locally verifies the blurred-source property via fallback).
- NOT proven off-device: actual AGSL output on his GPU. His phone shows it; item 4 of the phone test collects the diagnostics line if anything is still wrong.

## 1.0.62-pro (versionCode 85)
- 1.0.61 still looked broken on his phone. Root cause found by reading the device path, not the renders: the page snapshot was taken of the page host, which contains every glass panel, and each panel draws the previous snapshot inside itself. Every tick fed the last frame's glass back into the next snapshot, so the smear compounded and text ghosted and drifted.
- Second cause of the rainbow: both lens shaders masked the colour fringe with a smoothstep on distance from the panel centre normalised by its size. On a wide, short surface that mask is almost fully on well before the rim, so red and blue split across most of the bar.
- Fixed: `Glass.capturing` is set while `Frost.snapshot` draws, and every glass surface (Panel, FrostView, LensView) draws nothing during that pass, so the snapshot holds only the real page. Fringe and bend now use the rounded-rect distance field in pixels, inside a band capped at a fifth of the short side (`Glass.rimBand`, `Glass.rimNear`), in `Glass.Panel.PANEL_LENS` and `Frost.LENS`.
- Sharper sampling: page snapshot downscale 4 -> 2, dock and sheet 8 -> 4, blur radius 5 -> 6 at page scale and 3 -> 4 at dock scale, and the blur is skipped when the sparse page checksum has not changed.
- Capture failures are no longer silent: a throw from `content.draw` is logged to HisabGlass and counted by the watchdog, so a phone that cannot sample degrades to the flat look instead of painting quietly.
- Dark mode: strong tinted panels 0xC4/0x8A -> 0xA8/0x62, so the discs read as smoked glass rather than solid dark discs (his "1 failed" on 1.0.60).
- New tests: glassDrawsNothingWhileTheSnapshotIsTaken, rimBandKeepsTheFringeAtTheEdge, lensShadersMaskByDistanceFromTheRim. Suite 474 tests, 0 failures.
- Not provable off-device: the AGSL output on his GPU. Robolectric never runs RuntimeShader, so the tests pin the geometry decisions and the capture rule, and the phone shows the rest.

## 1.0.63-pro (versionCode 86)
- His instruction, 11 Dec 11:50 PM: remove liquid glass entirely from Hisab. Not disabled, removed.
- Deleted: Glass.java (glass Panel drawable, page snapshot and capture, PANEL_LENS AGSL shader, sampling watchdog, page checksum gating, tracked-view refresh, rim geometry) and Frost.java (snapshot capture, stack blur, FrostView, LensView, LENS AGSL shader, tier selection). Also the gooey-merge shader that the count stepper, copy pill and slide-to-confirm used.
- Removed from MainActivity: the draw-clock snapshot ticks, dock frost and sheet capture paths, the frost views and the glass diagnostics hook. The dock capsule position logic (capTarget) was real layout work and is kept, now on a plain frame.
- Removed from Settings: the "Liquid glass look" switch, the "Glass detail" Full/Simple row and the hidden Version-tap-5x diagnostics toggle. Strings removed from L2 and L3 so no dead keys remain in either language.
- Tests deleted: GlassPanelTest, FrostTest, FrostLayoutTest, LiquidGlassTest (44 tests). They covered code that no longer exists.
- Replaced, not disabled: Ui.card (surface + hairline), Ui.solid (flat fill), Ui.capsule, Ui.edge, Ui.shadeRect, Ui.Blobs (plain circles where the gooey merge was). The page colour wash moved to Ui.Wash and is kept, because it is the app's palette. Spring motion and the per-frame clock moved to Motion.java for the steppers, sliders and switches.
- Suite after the change: 57 classes, 430 tests, 0 failures.
