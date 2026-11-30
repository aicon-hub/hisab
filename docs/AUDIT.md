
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
