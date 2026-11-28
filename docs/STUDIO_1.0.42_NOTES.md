# Hisab Studio 1.0.42 test build (Stage 4, part 2)

Done:
- P3 (partly): the entry list shows 150 rows at a time with "Show more entries". With 20,000 invented rows the Entries tab took 5.5 s in the JVM test before, 1.3 s after. Home 0.8 s, Insights 0.4 s, Year report 0.2 s (JVM, not a phone).
- U1/U2/Q3 (partly): 19 close-and-reopen places in Year report, Trips, Wishlist, Filter sheet, Statement, Attachments, Bank SMS setup and Income sources now swap in place. Back-stack tests: one screen stays after repeated swaps, and Back closes it.
- A5: small tap targets get a 48dp touch area (TouchPad). A3: text uses sp, so it follows the Android font scale; a test checks 2x.
- Q1: long one-line methods in Settings, DriveBackup, BankSms and ChatBrain split one statement per line. Whitespace only.
- Q6: loose root files moved to docs/old. Nothing deleted.
- P7: experimental R8 + resource shrinking build, off by default (HISAB_R8=1). Separate APK on the release page, 8,195,562 bytes against 10,481,187.

NOT done: moving the data loading itself off the main thread (rows are paged, queries still run on the main thread), the other ~25-18 swap places that use different code shapes, M3 (no gap found by the Malayalam audit, not re-checked on a phone), M6 shortening of long help texts, full R8 testing.
