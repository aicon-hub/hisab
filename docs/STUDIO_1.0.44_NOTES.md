# Studio 1.0.44-pro notes (safety build)
No new features. See CHANGELOG.md and the AUDIT section 9 table for items 1 to 8.
Not run: androidTest MigrateTest (no emulator). Not touched: SMS permissions, R8 default, PIN rounds.
Known limits: undo does not restore photos replaced by a Drive restore; undo expiry uses the wall clock; widget, receivers and tile open their own Store; legacy Drive files in the older layout decrypt in memory.
