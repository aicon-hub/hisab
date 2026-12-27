<p align="center"><img src="docs/readme/hisab-banner.svg" alt="Hisab" width="100%"></p>

<p align="center">A money diary that stays on your phone. No account, no server, nothing to sign up for.</p>
<p align="center"><a href="#what-hisab-is">What it is</a> · <a href="#all-features">All features</a> · <a href="#the-two-apks">The two APKs</a> · <a href="#screens">Screens</a> · <a href="#privacy">Privacy</a> · <a href="#build">Build</a> · <a href="CHANGELOG.md">Version history</a></p>

> **Test builds, not a store release.** The newest build is [1.0.76-pro-test](https://github.com/aicon-hub/hisab/releases/tag/v1.0.76-pro-test), versionCode 102. It is signed with the release key and installed by hand. There is no store listing. Each build installs over the last one because the key is the same, so your entries stay where they are.

## What Hisab is

Hisab is one person's ledger on one phone. You write down what you spend, what you earn, what you move between your own accounts, and what you lend or borrow. It turns that into budgets, a forecast for the month, and a list of who owes you. It works with no account and no internet.

- **Nothing leaves the phone on its own.** There is no Hisab server. Four things can use the internet, and each one is started by you: a model or reader download you tap; a Google Drive backup if you turn it on; an exchange-rate lookup when you turn it on in the foreign-amount panel, which sends the currency code and the date and nothing else; and Check for updates in the github build, which tells GitHub which version is asking. If you sign in with Google for Drive backup, Google's profile photo is fetched from Google.
- **The database is encrypted.** The key that opens it is held by the Android keystore, which does not leave the phone. Photos and PDFs you attach are encrypted with AES-256-GCM.
- **Money is stored in paise, as whole numbers.** Never a decimal number, so totals and splits do not drift by a paisa.
- **It is a ledger, not a bank app.** No bank login, no loan or interest features, no ads, no analytics, no referral codes.

## All features

### Writing something down

The entry sheet opens on the amount and a big keypad, because the amount is what you came to type. Account, category, person, date, note and tags are one tap away and only appear when the entry needs them.

There are five kinds of entry: Spent, Income, Move (between your own accounts), Lent and Borrowed. Lent, borrowed and moves are kept out of your income and expense totals on purpose. Money you lent is not money you spent, and a move between your own accounts is not spending at all.

You can also type a line into the quick bar in the chat: "tea 40", "auto 25 yesterday", "ചായ 20". It reads English, Malayalam and Manglish (Malayalam written in English letters). Voice entry works the same way: say the line, it fills the sheet. Nothing is saved until you tap the button.

Other things the sheet handles: a foreign currency with a rate you type yourself, a photo or a PDF attached to the entry, and splitting a bill between people in exact paise.

### The ledger

Every entry, newest first, grouped by day. You can search by text or by a bare amount ("120" finds the 120 rupee entries). You can filter by kind, category, account, person, tag and date range at the same time. There is a calendar view, month by month. Deleting is a long press and a confirm, and what you delete sits in the Trash for 30 days.

### Accounts and people

Cash, bank, card and wallet accounts, each with a balance worked out from the entries in it. If you turn on bank messages, the bank's own balance from the message is shown on the card next to your ledger balance, with its date, and the difference if there is one. The two are never mixed, so an expense cannot be counted twice.

People have their own page with everything you lent and borrowed, and a running balance. You can send them a PDF statement, hand off a UPI payment for money you owe, and set a reminder for money someone owes you. Reminders are opened for you to send. Hisab never sends a message by itself.

### Planning

Monthly and weekly budgets per category, with carry-over of what you did not spend. A daily spending limit. Goals with a target and what you have saved so far. A round-up saving rule. A wishlist. Trips and events, which are tags with dates. Bills and repeats that come back weekly, monthly or yearly, with a confirm card before anything is added. A money diary.

### Insights

A category breakdown with a pie you can recolour yourself, a spending calendar, your busiest days, a forecast to the end of the month, income sources, net worth, subscriptions it has spotted from repeats, a year report, a year in review, and streaks.

### Ask Hisab

A chat over your own entries. It answers in English or Malayalam, and it shows the entries it used as the source of the answer, so you can check it.

Reading your entries and changing them are two separate switches, both in Chat settings. Every change it proposes arrives as a card you have to slide to confirm. It never deletes anything.

Questions that are only words are answered by rules on the phone. If you want it to answer in its own sentences, you can download a model: the smallest one that can answer is Qwen3.5 0.8B at 533 MB, one tap from the setup card. There is also **Hisab Tiny**, 14.9 MB, in the experimental section at the bottom of the models page. It runs on its own small runtime inside the app, and it only puts Hisab's own figures into words: no number ever comes from the model. It is English only for anything with a figure in it, so it cannot answer a Malayalam money question. Every download is checked against its SHA-256 before it is used.

### Reading bills and messages

- **Bill photos.** Take a photo of a shop bill, or pick one or several from the gallery, and Hisab reads the lines on the phone. It sorts each item into a category and shows a review sheet before anything is added. A photo only becomes a review sheet if it shows a total line and at least one of a rupee sign, a date or a shop name. If the bottom of the bill is not in the photo it says so and asks for another photo instead of guessing. If the items and the total do not agree it says that in red and lets you fix the rows. The total it picks is the one the items add up to, so an MRP total or a subtotal is never taken by mistake.
- **Bank messages.** With the SMS permission, Hisab reads balance messages from the big Indian banks (SBI, HDFC, ICICI, Axis, Kotak and more). It keeps the balance, not the message. It ignores one-time codes, unknown senders and anything it cannot read cleanly. Coverage is not guaranteed for every bank, and a sender's name can be forged, so check in your bank's own app.
- **UPI alerts.** With notification access, Hisab reads payment alerts from your UPI apps and offers to add the entry.
- **Screenshots, PDFs and other apps' files.** It can read a screenshot or a PDF into entries, and import a CSV from another money app.

### Backup and export

An encrypted backup file you keep yourself, or into your own Google Drive app-data folder if you turn that on. Restore checks the file and the password before it replaces anything, and tells you what it found. There is a CSV export, a monthly PDF statement, and a 24-hour undo copy taken before anything destructive.

### Lock and privacy switches

A PIN on the app's own keypad, stored as a salted hash, with an optional hint. Fingerprint or face unlock if the phone has it. The lock comes back when you leave the app: press home, come back, and the PIN is asked for again. It does not get in the way when the app itself sends you out to a photo picker or a file picker.

You can hide balances on the accounts and in messages, block screenshots and screen recording, and keep a local crash log that is only shared if you choose to share it.

### Appearance and language

Light, dark or follow the phone, with an optional pure black for dark. Ten colour themes plus Default, and a custom accent colour if none of them fit. Three bundled fonts (Inter, Lora, Poppins) and three text sizes. A Home layout you can rearrange section by section. The glass look is off by default; it is a switch in Look, and it costs battery on weak phones.

English, Malayalam and Manglish. Any currency, with Indian or International digit grouping. Dates as 24 Nov, Nov 24 or 24.11.2026. 12 or 24 hour time.

### Small things on the phone

A home screen widget, two small widgets, a quick settings tile, a notification you can pin for quick entry, a daily reminder at a time you pick, and one budget alert per category per month.

## The two APKs

Both are the same app. Pick one.

- **github** - includes Google's ML Kit, which reads bill photos. It needs Google Play services on the phone.
- **foss** - no Google dependency. It carries its own text reader, PP-OCRv6, which is downloaded once from inside the app and checked against its SHA-256.

They share one versionCode and one signing key, so either one installs over the other. Nothing else differs.

## What it cannot do

Said plainly, so nobody is surprised later.

- Categories are a flat list. There are no subcategories.
- No live exchange rates by default. The lookup is off until you turn it on in the foreign-amount panel; until then you type the rate yourself.
- No bank login and no automatic sync. Bank messages and UPI alerts depend on Android permissions and on message formats that were written from examples, so a new format can slip through.
- Models are big optional downloads. Ask Hisab answers questions about your money without one, but in its own words only with one.
- The tiny experimental model is English only where a figure is involved.
- The bill reader can misread a bad photo. That is why there is always a review sheet and a red line when the items and the total do not agree.

## Screens

Rendered by the app's own screenshot test with made-up sample entries, not photographs of a phone.

<table><tr>
<td align="center"><img src="docs/readme/home-light.png" width="200" alt="Hisab Home, light"><br>Home, light</td>
<td align="center"><img src="docs/readme/home-dark.png" width="200" alt="Hisab Home, dark"><br>Home, dark</td>
<td align="center"><img src="docs/readme/entry.png" width="200" alt="Hisab entry sheet"><br>Entry</td>
</tr><tr>
<td align="center"><img src="docs/readme/insights.png" width="200" alt="Hisab Insights"><br>Insights</td>
<td align="center"><img src="docs/readme/look.png" width="200" alt="Hisab Look settings"><br>Look and appearance</td>
<td align="center"> </td>
</tr></table>

## Privacy

No analytics, no crash upload, no advertising, no bank connection, and no reading of your notifications except the two features you switch on yourself. The network calls are the ones you start: a model or reader download, a Google Drive backup if you enable it, an exchange-rate lookup if you turn it on (currency code and date only), and Check for updates in the github build. Signing in with Google for Drive also fetches your Google profile photo. The privacy page is at [aicon-hub.github.io/hisab/privacy.html](https://aicon-hub.github.io/hisab/privacy.html).

## Build

Android 8.0 (API 26) and newer, arm64 only, compile SDK 36. Gradle and JDK 17:

```
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
export HISAB_STOREFILE=/path/to/keystore.jks
export HISAB_STOREPASSWORD=...
./gradlew :studio:assembleGithubRelease
./gradlew :studio:assembleFossRelease
```

Test builds are signed with the release key and published as GitHub prereleases. The keystore and its password are never in this repository.

The test suite runs on the desktop: `./gradlew :studio:testGithubDebugUnitTest`. The bill reader is tested from the images themselves through the app's own recogniser, and the shapes the phone's reader returns are kept as fixtures.

## Licence

GPL-3.0. See [COPYING.md](COPYING.md).
