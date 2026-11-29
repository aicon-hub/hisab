# Phone test, Hisab 1.0.45

Back up first (Settings > Backup). Mark each line PASS or FAIL and paste the result back. Do not skip the FAIL notes.

## 0. New app ID (do first)
1. This build installs as a separate app "Hisab" (in.aicon.hisab.pro). The old Studio 2 app stays installed with its data.
2. In the old app: Settings > Backup > make an encrypted backup file. In Hisab: restore that file. Check the entry count and balances match.
3. Open Settings > Backup > Google Drive and sign in (the new OAuth client can take a few minutes to start working). Note any error text.
4. Share an entry file or PDF: the share sheet must open and the file must attach.

## 0b. Profiles, avatar and widget
1. Home: the round picture has a small gear. Tap it: Settings opens.
2. Settings > Profiles > Add a profile, name it Organisation. Add a third, named Shop. Each starts empty.
3. On Home swipe up on the round picture: next profile. Swipe down: previous. Check the name on Home changes and entries differ.
4. Add one entry in each profile. Switch around: no entry shows in the wrong profile. Personal still has all its old entries.
5. Delete an entry in one profile, then Undo in the same profile. Nothing changes in the others.
6. Back up to Drive from two different profiles. Drive must hold separate files (hisab-backup.zip, hisab-backup-2.zip, ...), and restoring one must not change the other.
7. Widget: the lime Hisab logo shows at the left of Today. Tap + for quick add.

## 1. Chat overflow (top priority)
1. Open Chat, send 8 or more messages so the list scrolls. Old bubbles must stay inside the list. Title, chips and status bar stay clean.
2. Open Home, scroll up and down. Text must not draw over the status bar. Check Add entry too.

## 2. 100,000 row import, no freeze
1. Settings > Import entries from CSV > choose hisab-synthetic-100k.csv (invented rows) > Import.
2. A card shows "Importing entries" and "N of 100000 rows". No "isn't responding" dialog. Note the seconds it took.
3. Analysis > All time shows a total. Import the same file again: it should add 0.
4. Settings > Undo last import brings the data back to before.

## 3. Bulk delete in chat
1. Chat settings: Write on. Say "delete all food entries". A Confirm card shows the count. Cancel: nothing changes.
2. Say it again and Confirm. A progress card shows, then Undo appears. Tap Undo: entries come back.
3. Say "delete all": it asks which entries and changes nothing.
4. Write off: the same sentence changes nothing.

## 4. Chat settings
1. "switch to dark mode", "set text size to large", "turn off animations": each shows a Confirm card, then changes.
2. "change my pin" or "turn off app lock": refused, says to use Settings.

## 5. Food words
1. Add entries by voice or typing: ചോറ്, കഞ്ഞി, sadya, kuzhimandi. They land under Food.
2. Settings > Re-check Others > confirm. Older Others entries with food words move to Food. Undo works.

## 6. PIN dots and hint
1. With a 6 digit PIN: the lock screen shows 6 dots after the first unlock on this build (before that it may show 4). The app opens on the 6th digit only.
2. Settings > Privacy > change PIN: after the second entry a hint box appears. The hint cannot contain the PIN. Lock the app: "Show my PIN hint" shows it.

## 7. Month swipe
1. Entries tab: swipe right = previous month, left = next, on the month bar and anywhere on the list. Arrows still work.
2. With Reduce motion on: the month changes with no slide.

## 8. SMS on a sideloaded install
See docs/SIDELOAD_SMS.md. Note which menu showed "Allow restricted settings".

## Standing checks
Hide balances wording, animations-off setting, PDF write, Drive backup, encrypted database open after update.

## Paste-back template
```
1 Chat overflow: 
1 Home overflow: 
2 100k import seconds / ANR: 
3 Bulk delete / Undo: 
4 Chat settings: 
5 Food words / Re-check Others: 
6 PIN dots / hint: 
7 Month swipe: 
8 SMS: 
Other problems: 
```
