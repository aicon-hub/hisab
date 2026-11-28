# Hisab Studio 1.0.43 test build (scale fixes)

Branch studio-redesign only. Not a store release. Not tested on a phone.

## Changes
1. Backup failed with "Backup too large" at about 70,000 entries. Fixed. Backup and restore now stream, limit 160 MB, up to 600,000 rows. Round trip checked at 100,000 and 200,000 invented rows. Old backups still restore. (Review B-items, scale request)
2. Entries search and filters, month totals, Home today/month figures, Insights pie and previous month, round-up pot, widget, account balances and person balances are now computed in the database. Only the rows on screen are loaded.
3. New index tx_dest. Database version 4 to 5. It is created on first open after the update.
4. Chat answers "what is your duty" from built-in help. "Delete all food entries" and similar get a clear built-in answer (chat can only delete the last entry; nothing was changed). "Why" after that explains what chat can and cannot do. (M3)

## Timing in the test runner (JVM, not a phone), invented rows
| Step | 100k | 200k |
|---|---|---|
| Home | 0.76 s | 0.51 s |
| Entries this month | 1.3 s | 0.67 s |
| Entries all-time + search | 1.4 s (was 2.5) | 1.3 s |
| Insights | 0.43 s | 0.20 s |
| Insights all-time pie | 0.40 s (was 1.4) | 0.65 s |
| Year report | 0.21 s | 0.40 s |
| Net worth | 0.20 s (was 0.4) | 0.20 s |
| Accounts | 0.12 s | 0.12 s |
| Backup snapshot | 1.06 s, 15.2 MB (was failing) | 1.5 s, 30.6 MB |
| Drive zip | 0.82 s, 1.4 MB | 1.7 s, 2.7 MB |
| Restore | 2.85 s | 4.3 s |

## NOT done (moved to 1.0.44 onward)
Stage 5 features: backup health screen, restore preview, test restore, scheduled local backup, 24h pre-change snapshot, backup failure history, photo progress, AI chips/stop/caps/delete chat, search in Settings, calendar view, xlsx and yearly CSV, budget alerts and widget. Chat deleting many entries through the Confirm card. Chat control of settings. Chat overflow bug. Data loading off the main thread.

## Risks
- A 30 MB backup is held in memory once on a low-RAM phone. Not tested on a phone.
- The database upgrade runs on first open on the main thread (0.28 s at 200k in the test runner; a phone is slower).
- Malayalam for the new chat texts is my own translation and needs a native read.
