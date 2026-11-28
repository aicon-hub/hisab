# Phone test, Stage 4 (1.0.41)
Take an encrypted backup first.

1. Settings > Touch and motion > Reduce motion. Turn on. Open Home, Reports, add an entry. Expected: no slide or fade, charts appear at once. Result: PASS / FAIL / NOT TESTED
2. Turn it off. Expected: animations return. PASS / FAIL / NOT TESTED
3. Android "remove animations" on, then open Hisab. Expected: no animation. PASS / FAIL / NOT TESTED
4. Settings > Drive > Backup limits. Turn Wi-Fi only on, switch to mobile data, add an entry. Expected: no upload. Switch to Wi-Fi and reopen Hisab: it uploads. PASS / FAIL / NOT TESTED
5. Add 3 entries within a minute. Expected: one upload after the gap, not three. PASS / FAIL / NOT TESTED
6. Back up now twice in a row. Expected: both run. PASS / FAIL / NOT TESTED
7. Malayalam: Home greeting and Backup limits text read correctly. PASS / FAIL / NOT TESTED
8. Install over 1.0.40. Expected: data intact, PIN still set. PASS / FAIL / NOT TESTED

Regression: install over previous, PIN set, wrong-PIN lockout, Back from changed screens, Malayalam screens, TalkBack on Home and Add entry, large font, Drive backup/restore, SMS parsing with a redacted real bank message, PDF statement share, voice input, animations on a low-end phone, 20,000-row speed.

Paste-back: "1.0.41: 1 PASS/FAIL, 2 ... (one line per item, add notes for FAIL)".
