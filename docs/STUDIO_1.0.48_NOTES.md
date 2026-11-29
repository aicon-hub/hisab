# Studio 1.0.48 notes
Files touched: Trash, Store, ChatPage, L3, build.gradle, tests (Trash1048Test).
Cause: Trash built one row view per entry on the main thread (100,000 rows) and caused an ANR. Startup purge listed the photo folder once per entry.
Changed: paged Trash, bulk restore and empty, bulk trash, single-delete purge.
Not done: dynamic count text in the confirm boxes and toasts has no Malayalam yet. Not run on a device or emulator. Reported by Salman on 1.0.47.
