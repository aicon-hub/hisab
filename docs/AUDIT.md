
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

## 14. Build 1.0.49 (this build only)
- Flicker and long load reported on 1.0.48 recordings: FIX in tree (SQL totals, single rebuild on look change). Tests in Perf1049Test. Phone: items 1 to 6.
- About showed Version 1.0.43: FIX (reads installed version). Phone: item 7.
- Store open time on a big ledger: NOT changed, now measured (About line). Phone: item 1.
- 1.0.47 items (voice, food words, Insights swipe): no new evidence from the phone yet.
- Launch screen colour name, About logo, support QR (Salman 1:16 PM): ADDED. Tests in Brand1049Test. Phone: items 8 to 10.
- Malayalam: "Over by" now translated (regex), found by the screen-text test.
