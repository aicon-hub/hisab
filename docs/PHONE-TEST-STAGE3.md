# Phone test, Stage 3 (build 1.0.40): accessibility and Malayalam. Not tested on a phone yet.

Back up first. Mark each item PASS, FAIL or NOT TESTED with a note.

1. Install over 1.0.39. Expected: opens, data and photos kept. Result: ____
2. Malayalam, every main screen. Settings > Language > Malayalam. Open Home, Ledger, Insights, People, each Settings section, Accounts, Budgets, Goals, Repeats, Categories, AI models, Bank SMS, Reminders, Year review. Expected: no English sentences left (names of banks, AI models and your own entries stay). Note any English you see. Result: ____
3. Malayalam clipping. Same screens with Font size large. Expected: no cut-off text, lines not squashed. Result: ____
4. Dates in Malayalam. Ledger rows and Insights. Expected: "28 നവം", "വെള്ളി, 23 ഒക്ടോ". Result: ____
5. TalkBack on Home. Swipe through every item. Expected: each button or tile has a name; chart bars read a summary; icons like Back, Settings, Add entry are named. In Malayalam mode, labels are Malayalam. Result: ____
6. TalkBack on Add entry. Expected: keypad keys, Delete digit and Save are named. Result: ____
7. Error announcement. With TalkBack on, trigger a backup failure (turn off network, Back up now). Expected: the error is read out without touching the screen. Result: ____
8. Chat Confirm card (Hisab AI Write on). Ask the AI to add an entry. Expected: TalkBack announces "Confirm needed" and the text, then Yes and No can be reached. Result: ____
9. Light theme contrast. Muted grey text, green income and red spending in light mode. Expected: clearly readable. Note if the grey is too dark for your taste. Result: ____
10. Accent colours. Try all 16 accents in light and dark. Expected: text on the accent button is readable on every one. Result: ____

Not in this build (see notes): font-scale 130%/200% layout pass, 48dp target sweep, translation of built-in chat answers and the Write and Confirm sentences, shortening long old strings. Say if you want them next.

Regression (short): R1 install over previous (data kept). R2 PIN set and wrong-PIN lockout. R3 Back from every changed screen. R4 TalkBack on Home and Add entry. R5 large font. R6 Drive backup/restore. R7 SMS parsing with a redacted real bank message. R8 PDF statement share. R9 voice input. R10 animations on a low-end phone. R11 20,000-row speed. R12 photos still open.

Paste-back: "Build 1.0.40: 1 PASS, 2 FAIL (what I saw), 3 NOT TESTED"
