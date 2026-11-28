# Changelog

## 1.0.44 (test build, safety)
- The database opens on a worker thread behind a splash. The plain-to-encrypted migration keeps the old file until the new one is checked.
- Backup and restore use a cache file and stream, no whole-file byte array. Restore shows entries, dates and size first.
- Import, clear, sample load and restore save a safety copy for 24 hours, with an Undo in Settings.
- PIN pause uses the phone's elapsed time. A clock change or reboot restarts it.
- Release lint passes. 20 duplicate translations removed. Problems are logged to a local file. Chat screens no longer hold static views.
- Malayalam corrections from the native review.

## 1.0.43 (test build, scale)
- Backup and restore stream and work at 100,000 and 200,000 entries (failed at about 70,000 before).
- Entries, Home, Insights, round-up, widget and balances compute totals in the database. New index, database version 5.
- Chat answers "what is your duty", "delete all food" and "why" from built-in help.

## 1.0.42 (test build, Stage 4 part 2)
- Entry list opens one page of 150 rows at a time with "Show more entries". A month with 1,800 rows opened in about 5.5 s in the test; now about 1.3 s.
- Screens that closed and reopened themselves (Year report, Trips, Wishlist, Filter, Statement, Attachments, Bank SMS setup, Income sources) now swap in place. No slide out and back, no extra Back step.
- Small tap targets get a 48dp touch area without moving anything.
- Long methods in Settings, Drive backup, Bank SMS and AI chat split into one statement per line. No behaviour change.
- Old loose files at the top of the repo moved to docs/old. Nothing deleted.
- Experimental R8 size build (off by default, HISAB_R8=1). Not tested on a phone.


## 1.0.41 (test build, Stage 4 part 1)
- Database indexes on account, category, person, live-by-day and attachments (DB version 4, added on upgrade).
- Reduce motion switch in Settings > Touch and motion. On by default for low-memory phones.
- Drive backup limits: minimum gap between automatic uploads, Wi-Fi only option, daily cap. Back up now is never limited.
- Malayalam for the new texts and for the Home greetings.

## 1.0.40 (Stage 3), 1.0.39 (Stage 2), earlier: see docs/STUDIO_*_NOTES.md
