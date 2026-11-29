# Hisab 1.0.46 notes

Files touched: SpokenNumber (new), HomePage.parse, FoodWords, CategoryIcons, Recheck, SwipeScroll, InsightsPage, Charts (Donut), HisabWidget, MainActivity (SMS help), L3, colors, ic_launcher (two files), build.gradle.

Tests: 340, 0 failures.

Done: spoken amounts, joiner and chillu normalising, tolerant Re-check, Insights swipe and tab swipe, pie palette and animation, lime widget logo and default icon, SMS refusal help.

Not done: no change to Voice.java itself; the first mic tap still needs a second tap after the permission grant; no way around Android restricted settings (none exists in code); Malayalam number words outside the forms tested may not match; SMS parsing is still synthetic-pattern only.

Risks: number words in a note without digits can be read as an amount (for example "ten"), only when the text has no digits. The Insights tab-strip swipe zone and swipe feel need a phone check (Robolectric has no real layout).
