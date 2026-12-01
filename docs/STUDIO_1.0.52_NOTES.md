# Hisab 1.0.52 test build notes

Version 1.0.52-pro, code 75, app ID in.aicon.hisab.pro. Branch studio-redesign.

## Changed
- Ui: tap press animation respects animations off; switch rows flip when the row is tapped; type pills have a 44 dp minimum height.
- MainActivity: toast close, start-up fade, open-screen repaint (recolourLayers) on restyle and on a system theme change, sheet top margin equals the status bar height.
- MicButton: still sound-bar picture while listening with animations off.
- HomePage: week card snap-back respects animations off.
- EntrySheet: 10 whole-digit limit with a message, hold delete to clear, chips 44 dp minimum.
- Kit and Pages: two-line cut for titles, one-line amounts, larger action tap area.
- LedgerPage: month, calendar, filter and clear-search buttons 44 dp (clear 40 dp).
- L3: one new Malayalam entry.

## Not changed
- No new feature, no new permission, no network. allowBackup false.
- Home and Insights layout, colours, fonts and text are as in 1.0.51.

## Known limits
- A new entry with no category chosen saves as the last category without showing it selected.
- Two big numbers added together can pass the amount limit.
- Text sizes above Large were not checked.
- The 1.0.50 blank Look frame is not proven to be the stale-background bug fixed here.

## Tests
Ui1052Test (14). See AUDIT.md section 17 and PHONE-TEST-1.0.52.md.
