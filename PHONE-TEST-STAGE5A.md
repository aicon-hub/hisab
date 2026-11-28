# Phone test 1.0.43 (mark each PASS / FAIL / NOT TESTED)
1. Install over 1.0.42. Expected: opens, data and PIN intact. Result:
2. Settings, Backup now (local). Expected: succeeds, no "too large". Result:
3. Restore that backup. Expected: same entry count. Result:
4. Entries tab, search a word, Back. Expected: fast, same results, Back returns. Result:
5. Home and Insights totals. Expected: same numbers as before the update. Result:
6. Chat: "what is your duty". Expected: built-in help text. Result:
7. Chat: "delete all food entries". Expected: explains only last entry can be deleted, nothing changed. Result:
8. Chat: "why". Expected: explains what chat can and cannot do. Result:
9. Switch to Malayalam, repeat 6 to 8. Expected: Malayalam text. Result:
Regression: PIN set, wrong-PIN lockout, Back on changed screens, TalkBack on Home and Add entry, large font, Drive backup/restore, SMS parse (redacted real message), PDF share, voice input, 20,000-row speed.
Paste-back: "1.0.43: 1 P, 2 P, 3 F (what happened) ..."
