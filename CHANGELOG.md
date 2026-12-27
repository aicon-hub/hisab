# Changelog

## 1.0.76-pro-test (versionCode 102)
Bill reading, rebuilt around what the phone's reader actually returns.
- A label and its amount often arrive in one cell ("NAIL 2 INCH 40"): the amount is now read from the end of a cell, with a thousands comma or a decimal comma, and taken off the item name. A single-cell row is an item.
- The total is chosen by reconciling with the items, tax and charges, so a subtotal never wins while the grand total agrees, and every candidate is kept.
- A service charge is counted apart from GST. A pharmacy net line under an MRP item replaces the MRP. A fuel receipt with no item rows becomes the one entry instead of being refused.
- A photo that is not a bill gets no review sheet; a cut-off bill asks for another photo.
- Several photos in one selection are read into one review sheet.
- The foss reader (PP-OCRv6) can be run on a computer against the real models, so the bill tests assert on the recogniser's own output rather than on tidy text.

## 1.0.75-pro-test (versionCode 101)
The four faults the five test bills found: the biggest number on a supermarket page is the MRP total, a service charge was being counted as GST, a pharmacy item's net line was ignored, and a one-line fuel receipt was refused.

## 1.0.74-pro-test (versionCode 100)
A photo that is not a bill gets no review sheet, and the refusal says what it could not find. A photo picked while Android rebuilt the app still lands.

## 1.0.73-pro-test (versionCode 99)
The app lock comes back when he leaves the app and returns; a picker the app opened itself does not count as walking away. A stored date that does not parse can no longer take a screen down. A reminder time that is not a number falls back to 12:30 instead of throwing during start-up.

## 1.0.72-pro-test (versionCode 98)
The chat's typing box stays on the keyboard and never jumps to the top of the screen when the keyboard opens.

## 1.0.71-pro-test (versionCode 97)
An Experimental section for two tiny models, each with its real size, its licence and what was measured: SmolLM2 135M got 27 of 42 English questions right and 1 of 14 Malayalam ones; TinyChat has not been measured on Hisab questions at all. Neither is a default and neither is offered on the one-tap card.

## 1.0.70-pro-test (versionCode 96)
Test build. The one-tap card test knows the foss build has no downloads.

## 1.0.69-pro-test (versionCode 95)
Both flavours share one versionCode from here, so the same application ID and key install in place in either direction.

## 1.0.68-pro-test
The chat keeps the newest answer in view when the keyboard shrinks the list.

## 1.0.67-pro-test (versionCodes 91 / 92)
Test build.

## 1.0.66-pro-test (versionCodes 89 / 90)
Test build.

## 1.0.65-pro-test (versionCode 88)
Plain light by default: no wallpaper wash and the glass look off unless it is turned on. Insights order changed, and the Home avatar opens the profile list.

## 1.0.64-pro-test
The liquid glass look came back, from the MuhammadaliMS/liquid-glass model, with 22 backgrounds and a photo picker.


## 1.0.63 (test build)
*This entry describes 1.0.63 only. The glass came back in 1.0.64, and from 1.0.65 it is off by default rather than removed.*

The liquid glass is removed from the app, not switched off.
- The glass panels, the page snapshot and capture path, both lens shaders, the gooey-merge shader, the sampling watchdog and the frosted dock and sheets are gone from the code.
- What is left is a flat design on the same palette: solid cards and bars with one hairline edge, flat accent surfaces, the same colour washes behind the page, same themes, accents, fonts and sizes, and cards keep a soft shadow.
- Settings > Look no longer has a glass switch or a glass detail row, and the hidden diagnostics toggle is gone with it.
- The count stepper, the copy pill and the slide-to-confirm used the gooey merge, which was part of the same liquid family, so they draw plain shapes now.
- Full suite: 57 classes, 430 tests, 0 failures. The 44 tests in the four deleted glass test classes went with the code they covered.

## 1.0.62 (test build)
The fix for why 1.0.61 still looked broken on a phone.
- The page snapshot contained the glass panels themselves, and every panel drew the previous snapshot inside itself, so each tick fed glass back into glass. Every glass surface now draws nothing while the snapshot is taken.
- The colour fringe was masked by distance from the panel centre, so on a wide short surface it split red and blue across most of the Type-it bar and the dock. Fringe and bend now use the rounded-rect distance field inside a 7dp rim band.
- Page snapshot at 2x downscale (was 4x), dock and sheet at 4x (was 8x), blur raised to match and skipped when the page has not changed.
- Capture failures are logged and counted by the watchdog instead of being swallowed.
- Dark-mode panels less opaque, so the discs read as glass rather than solid discs.
- 474 tests, 0 failures, including three new glass tests.

## 1.0.61 (test build)
- Glass sampling watchdog: three sampling failures drop the whole app to the plain 1.0.59 look instead of breaking.
- Redraw churn fixed with reusable buffers and a sparse page checksum gating repaints.
- Look > Glass detail: Full or Simple, in English and Malayalam.
- HisabGlass log lines, and a hidden diagnostics line on Home (Settings > About, tap Version 5 times).
- Dock capsule no longer samples outside the snapshot.
- 471 tests, 0 failures.

## 1.0.60 (test build)
- Ten colour themes from Salman's palettes, plus Customise this theme: Background, Surface, Cards, Text, Soft text, Lines and Accent, per theme and per light or dark mode, with Reset.
- Glass now samples the page behind every panel instead of shading only.
- UPI log no longer loses lines when two alerts land in the same millisecond.
- 429 tests, 0 failures.

## 1.0.59 (test build)
Fix: on Android 13 and up the 1.0.58 dock and frosted sheets grew to cover the whole screen. The frost underlay asked for all available space inside a wrap-size container, so the dock's glass face filled the screen and hid the page. The frost now reports no size while its container measures, and fills the container only at layout time. Layout tests pin the dock and sheet bounds so this cannot come back.
- If frost capture ever fails on a phone, the dock and sheets now fall back to the plain flat look instead of breaking the screen.

## 1.0.58 (test build)
Real liquid glass: what is behind the glass is now actually blurred and bent, not just tinted.
- The dock frosts what scrolls behind it, live. On Android 13+ a GPU shader blurs and bends the content like a lens, with a bright edge light. Android 12 blurs with the system effect. Android 8 to 11 blur in software. Low-memory phones keep flat translucent glass.
- Cards are now truly translucent with a soft depth shadow, so the accent glow shows through.
- Bottom sheets frost the page behind them.
- The frost refreshes at most 20 times a second; during very fast scrolling it can trail by a frame or two.
- Reduce motion is untouched: blur is not motion. The liquid glass look switch still turns everything back to solid.

## 1.0.57 (test build)
The liquid glass look now covers the whole app, not only the nine controls.
- New "Liquid glass look" switch at the top of Settings > Look, on by default. Cards, pills and buttons become smoked glass: translucent body, lighter top, a specular rim that fades down and a bright hairline along the top edge. Pages get a soft accent glow behind the glass.
- Touch and motion now says whether animations are running and why not (Reduce motion, or the phone's animation scale being off).

## 1.0.56 (test build)
Liquid glass kit: smoked-glass controls with gooey morphing, built from 2D distance-field (smooth-min) math and spring physics, drawn in code. On Android 13+ the merge runs on the GPU; older phones get a bitmap merge. Reduce motion is respected everywhere.
- Liquid Copy on the UPI ID copy button and on chat bubbles: the pill melts into "Copied".
- Hold to Delete on Trash rows and Empty the Trash: hold until the red fill completes; a tap alone never deletes.
- Slide to Confirm on the chat Confirm card: drag the puck to the end, release to confirm. TalkBack and a plain click still confirm.
- Voice Note pill while the mic listens, on Home and in Chat: red dot, live sound bars and a timer in one glass capsule.
- Elastic sliders for the custom accent colour: the puck stretches with your drag and springs back.
- Share Bloom button in Settings > About next to Share Hisab.
- Live Search on the Ledger: a glass search button that springs open into the search field.
- Count stepper for Split a bill: one glass capsule with minus, count and plus, a blob swells on the tapped side.
- Theme Switch for Pure black in dark mode: a glass toggle with an eclipse knob.


## 1.0.55 (test build)
- Ten colour themes from Salman's palettes: Midnight Emerald, Sunset Coral, Arctic Ice, Royal Sapphire, Champagne Gold, Dusty Rose, Cyber Lime, Teal Ocean, Amethyst, Burnt Copper. Settings > Look > Colour theme (a swatch row and a list). Default stays the normal look.
- Customise this theme: change the background, surface, cards, text, soft text, lines and accent of the chosen theme with colour sliders, or reset to the theme colours. Changes are kept per theme and for light or dark mode separately.
- Picking an accent colour or a custom accent colour switches the colour theme back to Default.

## 1.0.54 (test build)
- Hisab brain: a small offline model (about 1.7 MB, from the hisab-brain repo) helps Chat when the normal rules do not understand a sentence. It names the action (add expense, add income, what is left, how much spent, help, dark or light mode, reduce motion) and finds the amount, category or setting. The sentence is then run through the normal rules, so every change still shows the Confirm card. It never deletes.
- Settings > Hisab AI > "Hisab brain (offline helper for chat)" switch, on by default. Nothing leaves the phone.

## 1.0.53 (test build)
- Reduce motion is now also in Settings > Look > Touch and motion (it was only under Your data).
- With animations off, a pressed button dims at once and returns when you lift your finger, so taps still show a response. In 1.0.52 there was no response at all.
- Foreign amount: the currency code is a list (Gulf and Arab currencies, USD, EUR, GBP, CNY, CAD and more) with an Other code option to type any code.
- Categories: touch and hold a category (on the Categories page or the entry screen) to move it earlier or later, or delete it.
- Category icons: 107 more icons.
- UPI page: a note on Protected message alerts and bank SMS limits.

## 1.0.52 (test build)
Screen fixes from a code review of every screen. No new features.
- Animations off now means off everywhere: the press-down shrink on every tap, the week card snap-back, the toast fade and the start-up logo fade no longer animate. Before, a tap still shrank the tile.
- The mic button shows the sound bars while it listens even with animations off. Before it showed nothing, so you could not tell it was listening.
- A look or dark-mode change now repaints screens that are open (their background and dim layer). Before, an open page could keep the old colours.
- A tall sheet (the new entry sheet with the keyboard up) stays below the status bar.
- Amounts stop at 10 whole digits and say so. Before, longer numbers were accepted while typing and then refused on save with "Enter an amount first".
- Hold the delete key on the keypad to clear the amount.
- Long notes and names are cut at two lines with "..." in entry rows and list rows, and the amount stays on one line.
- Tapping the label of a switch row flips the switch, not only the small switch.
- Bigger touch areas: See all, Edit, Manage links, type pills, entry chips, and the ledger month, calendar and filter buttons (44 dp or more).

## 1.0.51 (test build)
- UPI payment alerts (new, off by default): Hisab can read payment notifications from UPI apps on the phone and add them as entries. You turn it on in Settings > UPI payment alerts and give Notification access. Nothing is sent anywhere. Only the amount, name and result are kept, never the alert words.
- Known apps: Google Pay, PhonePe, Paytm, BHIM, Amazon Pay, CRED, Navi, super.money, MobiKwik, Freecharge, Airtel Thanks, PayZapp and bank apps (SBI YONO, FedMobile, HDFC, ICICI iMobile, Axis, Kotak, IDFC FIRST). Any other app can be turned on, or add one by its package name. Optional "any app" switch reads every app except messaging and email apps.
- Settings: each app on or off; add automatically or ask me (all, or per app); account, category and mode per app; minimum amount; ignore words; payments out and money received separately; skip OTP and promo alerts; word-to-category rules; reading hours; same-payment window; a review list of what was read or ignored; custom formats with {amount} and {who}; a try box.
- A payment seen in both the bank SMS and the UPI alert is added once (same amount within the window, one to one).

## 1.0.50 (test build)
- Start-up: the plain "Hisab" spinner screen is gone. The AiCoN logo screen shows from the first moment and the logo animation plays while the ledger opens. The same screen is kept, so the animation does not restart. It uses the colours of your last run, saved in a small file with no entries or names.
- Buy the developer a coffee: the QR is at the top. Only the UPI ID is shown (no name). Copy UPI ID button. Tapping the QR opens your UPI app with no amount set. Hisab only opens the app and never sees the payment.
- Look changes: a rebuilt page is put back at its scroll position before its first frame, so it no longer jumps up for one frame.

## 1.0.49 (test build)
- Home opens much faster with very many entries. The month totals, week bars, streak and month forecast now come from the database instead of loading every entry (the streak alone read all 100,000 entries). On a computer test with 100,000 entries, building Home went from about 2.4 s to about 0.4 s.
- Insights uses the same totals for the month, six months, busiest days, top notes and cash against digital.
- Changing the look (Appearance, accent colour, Pure black, date format) now rebuilds the screens once, not three times. The Appearance sheet no longer sits frozen for seconds.
- Launch screen: the colour name is gone. It now shows the AiCoN logo and "by AiCoN".
- Settings > About: the AiCoN logo is on "A note from AiCoN". New "Buy the developer a coffee" (in the main Settings list and in About) opens a page with a UPI QR code (a bundled picture). Hisab does not handle or read any payment.
- Settings > About shows the real version and the time the last start took (store open, first screen), so slow starts can be measured on the phone.

## 1.0.48 (test build)
- Trash with very many entries no longer freezes the app. It shows 50 rows at a time with Show more, and a count at the top.
- Trash has Restore all and Empty the Trash. Both ask first, run with a progress card, save a safety copy first, and can be undone for 24 hours.
- Deleting many entries by chat is faster (500 per database statement). Clearing entries older than 30 days from the Trash at app start is a single delete and no longer scans the photo folder once per entry.

## 1.0.47 (test build)
- Voice: the mic asks for permission and starts on the same tap. The manifest now declares the speech service query so Android 11+ shows the recogniser to Hisab. A failure shows a reason and an error number.
- Malayalam amounts: more spellings of forty, twenty and joined numbers (ഇരുപത്തിയഞ്ച്), endings in ു, and രൂ, രൂപ, ഉറുപ്പിക. When no amount is found the message shows what was heard.
- Pie colours: Settings > Pie colours lets you pick each slice from 12 medium tones, with Reset.
- Three small widgets: Add (1x1), Today (2x1), Month (2x1).
- The profile chip says which profile is open and which one a tap opens, and asks you to name an unnamed profile.

## 1.0.46 (test build)
- Amounts said in words now work in quick add and voice: Malayalam (ഇരുപത്, നൂറ്റിയമ്പത്, രണ്ടായിരം), Manglish (irupathu, nooru anpathu) and English (fifty, one lakh). "ബിരിയാണി 40" with Malayalam or Latin digits still works.
- Food words: Malayalam text with invisible joiner characters or the old chillu spelling is matched. Re-check Others also finds categories named like "Food & drinks" and "Others".
- Insights: swipe anywhere to change the month (the year when By category is on This year). Swipe on the tab strip to switch This month, This year, All time. The pie shows its period.
- Pie: medium tone colours and a new load animation (spin, sweep with a small overshoot, total fades in). Off when animations are off.
- The widget logo and the default app icon are lime. Orange is no longer the default.
- When Android blocks the SMS permission for an app installed from a file, Hisab explains it and opens App info, where "Allow restricted settings" is.

## 1.0.45 (test build)
- Any number of profiles (Personal, Work, Organisation or any name). Each is a separate ledger with its own database and its own Drive backup file. Add them in Settings > Profiles. Personal keeps its original file.
- The round picture on Home has a small gear so it reads as Settings. Swipe up for the next profile and down for the previous one. Tap still opens Settings.
- The 24 hour Undo copy is now kept per profile, so Undo in one profile can never restore another profile's data.
- The widget shows the Hisab logo.
- The app ID is now in.aicon.hisab.pro and the app name is "Hisab". It installs next to the old Studio 2 app as a separate app. Move your data with an encrypted backup and restore (docs/STUDIO_1.0.45_NOTES.md). Google Drive sign-in uses a new OAuth client for the new ID.
- Chat no longer draws old messages over the title. The mic button used to un-clip every parent view, including Home's scroll view; it now stops at the first scroll view.
- Imports (CSV, shared ledger, Hisab PDF) run on a worker thread behind a progress card, in one transaction that rolls back on any error. Fixes the "isn't responding" freeze at 100,000 rows. The duplicate check uses a set, so 100,000 rows import in about 5 s on a computer (was 34 s).
- Chat can delete many entries (by category, period or everything) after a Confirm card, with the 24 hour Undo and the Trash.
- Chat can change simple settings after a Confirm card. App lock, PIN, fingerprint, backup password and the Drive account stay in Settings.
- Food words list (Malayalam, Manglish, English) for category guesses. New Settings action "Re-check Others".
- The lock screen shows one dot per digit of the PIN. Optional PIN hint.
- Entries list: swipe right for the previous month, left for the next, with a short slide.
- Notes for sideloaded SMS permission on Android 13 and newer: docs/SIDELOAD_SMS.md.

## 1.0.44 (test build, safety)
- The database opens on a worker thread behind a splash. The plain-to-encrypted migration keeps the old file until the new one is checked.
- Backup and restore use a cache file and stream, no whole-file byte array. Restore shows entries, dates and size first.
- Import, clear, sample load and restore save a safety copy for 24 hours, with an Undo in Settings.
- PIN pause uses the phone's elapsed time. A clock change or reboot restarts it.
- Release lint passes. 20 duplicate translations removed. Problems are logged to a local file. Chat screens no longer hold static views.
- Malayalam corrections from the native review.

## 1.0.43 (test build, scale)
- Backup and restore stream and work at 100,000 and 200,000 entries (failed at about 70,000 before).
- Entries, Home, Insights, round-up, widget and balances compute totals in the database. New index, database version 5.
- Chat answers "what is your duty", "delete all food" and "why" from built-in help.

## 1.0.42 (test build, Stage 4 part 2)
- Entry list opens one page of 150 rows at a time with "Show more entries". A month with 1,800 rows opened in about 5.5 s in the test; now about 1.3 s.
- Screens that closed and reopened themselves (Year report, Trips, Wishlist, Filter, Statement, Attachments, Bank SMS setup, Income sources) now swap in place. No slide out and back, no extra Back step.
- Small tap targets get a 48dp touch area without moving anything.
- Long methods in Settings, Drive backup, Bank SMS and AI chat split into one statement per line. No behaviour change.
- Old loose files at the top of the repo moved to docs/old. Nothing deleted.
- Experimental R8 size build (off by default, HISAB_R8=1). Not tested on a phone.


## 1.0.41 (test build, Stage 4 part 1)
- Database indexes on account, category, person, live-by-day and attachments (DB version 4, added on upgrade).
- Reduce motion switch in Settings > Touch and motion. On by default for low-memory phones.
- Drive backup limits: minimum gap between automatic uploads, Wi-Fi only option, daily cap. Back up now is never limited.
- Malayalam for the new texts and for the Home greetings.

## 1.0.40 (Stage 3), 1.0.39 (Stage 2), earlier: see docs/STUDIO_*_NOTES.md
