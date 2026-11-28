# Hisab Studio 2, 1.0.40 test build (Stage 3: accessibility and Malayalam)

- M1, M2, M5: a screen audit test opens every main screen in Malayalam and fails when a text has no Malayalam. About 250 texts were missing; all are translated now. Sentences with numbers and dates use templates (L3.java) instead of exact lookup. Joined texts ("Food · Cash"), padded labels and dates are handled.
- A1: spoken labels (content descriptions) now go through the Malayalam table. A test fails when a tappable view on the main screens has no spoken name.
- A2: error toasts are announced at once (assertive live region); normal toasts politely. The chat Confirm card is announced as "Confirm needed" plus its text.
- A5: light theme grey text, income green and spending red were below 4.5:1. Darkened. A test checks ink, muted, income and spending colours in all themes and text on all 18 accents.
- M4: docs/MALAYALAM-REVIEW.md lists every new string.
Not done: font scale 130/200% pass (A3), 48dp sweep (A4), sign or word beside income and spending colour (A7, only a basic check), translation of built-in chat answers and Write/Confirm sentences (M3), shortening long old strings (M6), Malayalam line height and clipping on a real phone. The haptics switch (A6) was already there ("Touch and motion").
