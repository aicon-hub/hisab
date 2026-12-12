<p align="center"><img src="docs/readme/hisab-banner.svg" alt="Hisab" width="100%"></p>

<p align="center">A private, on-device money ledger for Android: expenses, income, transfers, and money lent or borrowed.</p>
<p align="center"><a href="#what-hisab-is">What it is</a> · <a href="#all-features">All features</a> · <a href="#screens">Screens</a> · <a href="#privacy">Privacy</a> · <a href="#build">Build</a> · <a href="CHANGELOG.md">Version history</a></p>

> **Test builds, not a store release.** The newest build is [1.0.63-pro-test](https://github.com/aicon-hub/hisab/releases/tag/v1.0.63-pro-test), signed with the release key and installed by hand. There is no Play Store or F-Droid listing yet. Every build updates in place over the previous one with the same key.

## What Hisab is

Hisab is one person's ledger, kept on one phone. It records what you spend, what you earn, what you move between your own accounts, and what you lend or borrow, and it turns that into budgets, forecasts and dues without an account, a server or a sync service.

- **No account, no server.** There is no sign-up and no Hisab backend. Your entries stay on the phone.
- **Encrypted at rest.** The database key is wrapped by an Android Keystore key that never leaves the phone, and attached photos and PDFs are encrypted with AES-256-GCM.
- **Exact money.** Every amount is stored as whole paise, never as a floating point number, so totals and splits never drift.
- **Honest scope.** No interest or loan features, no bank linking, no ads, no analytics, no referral schemes.

## Design choices

| Choice | What it means in use |
| --- | --- |
| Amount first | Entry starts with the amount and a big keypad; account, category and person appear when the entry needs them. |
| Debt is not spending | Lent, borrowed and transfers stay out of income and expense totals; a person's page keeps the running balance. |
| You confirm, then it happens | Chat and voice prepare a change and show a confirm card. Deleting is never started by the AI. |
| Flat, quiet surfaces | Solid cards with a hairline edge on the app's colour washes. The liquid glass look was removed in 1.0.63. |
| Your data leaves only if you move it | Backup to your own Google Drive or a local encrypted file, a CSV export, or a shared ledger file you hand over yourself. |

## All features

| Area | What is in 1.0.63 |
| --- | --- |
| Recording | Quick bar that reads "tea 40" or "auto 25 yesterday" in English, Malayalam and Manglish; voice entry; five entry kinds (Spent, Income, Move, Lent, Borrowed); own number pad; category, account, person, date, note, tags; foreign currency with a rate you type; photo or PDF attachments; split bill in exact paise. |
| Ledger | Full list by day, search by text or a bare amount, filters by kind, category, account, person, tag and date, calendar view, month navigation, read-aloud, long-press delete with a 30-day Trash. |
| Accounts and dues | Cash, bank, card and wallet accounts with derived balances; bank-SMS balance on the card; people with lent and borrowed history; per-person PDF statement; UPI hand-off for money you owe; optional reminders to people who owe you. |
| Planning | Monthly and weekly budgets, budget carry-over, daily spending limit, goals, savings-rate goal, round-up saving, wishlist, trips and events (tag based), bills and repeats, money diary. |
| Insights | Category breakdown and pie with your own slice colours, spending calendar heat map, busiest days, month-end forecast, income sources, net worth, detected subscriptions, year report, year in review, streaks. |
| Ask Hisab | Rules-only chat over your own entries in three languages with the entries it used as sources; read and write are separate switches; optional GGUF models downloaded to the phone with SHA-256 checks; a small offline model for sentences the rules miss. |
| Automatic capture | Bank SMS from 20 Indian banks, UPI payment alerts, bill photo scanning, screenshot and PDF import, CSV from other apps, shared ledger files. |
| Backup and export | Encrypted local backup, optional Google Drive backup into your own Drive app-data folder with limits, streamed restore, CSV export (entries or everything), monthly PDF statement, 24-hour undo copy before anything destructive. |
| Privacy and security | PIN with the app's own keypad and a salted hash only, fingerprint or face unlock, hide balances, encrypted attachments, local crash log you choose to share. |
| Appearance | Light, dark or system, optional pure black, ten colour themes plus Default, per-theme custom colours for light and dark, custom accent, three bundled fonts, three text sizes, per-section Home layout, Reduce motion, haptics. |
| System | Launcher widget, small 1x1 and 2x1 widgets, quick settings tile, persistent quick-add notification, daily reminder, one budget alert per category per month. |
| Language and formats | English, Malayalam and Manglish; currency selection; Indian or International number grouping; DMY, MDY or YMD dates; 12 or 24 hour time. |

Known limits, in plain words: categories are flat with no subcategories, no live exchange rates are fetched, SMS and UPI capture depend on Android permissions and on message formats written from examples, and AI models are large optional downloads. The full list, including what is half-built, is in [the features document](docs/HISAB-FEATURES-1.0.63.docx).

## Screens

Rendered from the 1.0.63 build by the app's own screenshot test, with synthetic sample records. Not photographs of a phone.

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

No analytics, no crash upload, no advertising SDK, no bank connection, no notification scraping beyond the two features you switch on yourself. The only network calls are a deliberate model or engine download and the Google Drive backup you enable. Read the privacy page at [aicon-hub.github.io/hisab/privacy.html](https://aicon-hub.github.io/hisab/privacy.html).

## Build

Android 8.0 (API 26) and newer, arm64 only, compile SDK 36. Built with Gradle and JDK 17:

```
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
export HISAB_STOREFILE=/path/to/keystore.jks
export HISAB_STOREPASSWORD=...
./gradlew :studio:assembleRelease
```

Release APKs are signed with a release key and published as GitHub prereleases. The keystore and its password are never in this repository.

## Licence

GPL-3.0. See [COPYING.md](COPYING.md).
