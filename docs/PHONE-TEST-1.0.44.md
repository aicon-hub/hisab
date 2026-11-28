# Phone test, build 1.0.44-pro (safety build)

Take an encrypted backup first. Mark each line PASS, FAIL (what you saw) or NOT TESTED.

## Install and start
1. Install over 1.0.42 with data kept. App opens, data is there.
2. Install over 1.0.43 with data kept. Same check.
3. First launch with a large database: a plain splash shows, no freeze, then Home.
4. Kill the app during the splash, open again. Data still there.

## Backup, restore, undo
5. Encrypted backup: export, then Restore. The preview shows entries, dates, size before anything changes.
6. Wrong password or a damaged file: nothing changes.
7. After a restore, Settings shows "Undo last import, clear or restore". Tap it. Data is as before.
8. Import a CSV, then undo. Same for a shared ledger and a PDF ledger import.
9. Clear data, then undo. Load sample data, then undo.
10. Backup and restore of a large file on a low-RAM phone: no crash.
11. Drive backup and restore (report to Salman before any Google sign-in). PDF share.

## PIN
12. Wrong PIN until lockout. Move the clock forward an hour: the full pause starts again.
13. Restart the phone during a pause: the full pause starts again.

## Screens
14. Back from every screen touched: Settings, Ask Hisab, Models, Backup.
15. Ask Hisab: open, ask, leave, come back, rotate. No overflow, no crash.
16. SMS with a redacted real message.
17. Malayalam on Home, Add entry, Settings, Insights. TalkBack on Home and Add entry.

## Malayalam rows to confirm on screen (from your review, section 4)
- DIRECTION: "ദിശ" or "വരവ് / ചെലവ്"?
- Accounts and dues: does the screen also list what you owe?
- Moves (now കൈമാറ്റങ്ങൾ): is it transfers between accounts?
- Move button (മാറ്റുക or കൈമാറുക): two meanings share one key.
- Busiest days: by spending?
- Cash or digital (ക്യാഷോ): payment type choice?
- Ask Hisab long text: the quoted toggle labels match the screen.
- "പഴയത്" and "കഴിഞ്ഞ 30 ദിവസം സ്കാൻ ചെയ്യുക" match the real labels.

## Regression
18. Add, edit and delete an entry. 19. Budget alert. 20. Reminders. 21. Widget. 22. Trash restore. 23. Hide balances.

## Paste back
Build 1.0.44: 1 PASS, 2 FAIL (what I saw), 3 NOT TESTED
