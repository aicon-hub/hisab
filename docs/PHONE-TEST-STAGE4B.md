# Phone test, Stage 4 part 2 (1.0.42)
Take an encrypted backup first.

1. Entries tab in a month with more than 150 entries. Expected: first 150 show fast, "Showing 150 of N" and "Show more entries". Tap: 150 more. PASS / FAIL / NOT TESTED
2. Change month, then back. Expected: list starts at 150 again. PASS / FAIL / NOT TESTED
3. Year report, tap previous year three times, then Back once. Expected: no slide flicker, one Back returns to the tab. PASS / FAIL / NOT TESTED
4. Entries filter: change category, from date, to date. Expected: the sheet updates in place, one Back closes it. PASS / FAIL / NOT TESTED
5. Trips and Wishlist: add and remove an item. Expected: same, no flicker, one Back. PASS / FAIL / NOT TESTED
6. Tap small icons (month arrows, row icons) at the edge. Expected: they register. PASS / FAIL / NOT TESTED
7. Android font size at largest, open Home, Entries, Settings. Expected: readable, nothing cut off badly. PASS / FAIL / NOT TESTED
8. Malayalam: "Show more entries" and "Showing 150 of N". PASS / FAIL / NOT TESTED
9. R8 build only (Hisab-1.0.42-pro-test-R8-experimental.apk, uninstall not needed, same key): opens, PIN works, backup to Drive works, SQLCipher data opens, AI model download and chat work. PASS / FAIL / NOT TESTED

Regression: install over previous, PIN set, wrong-PIN lockout, Back from changed screens, Malayalam screens, TalkBack on Home and Add entry, large font, Drive backup/restore, SMS parsing with a redacted real bank message, PDF statement share, voice input, animations on a low-end phone, 20,000-row speed.

Paste-back: "1.0.42: 1 PASS/FAIL, 2 ..." with a note for each FAIL.
