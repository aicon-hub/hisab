# Studio notes 1.0.55: ten colour themes
Source: six shades per palette, dark to light, from Salman's palette screenshots (uiuxaadi), sent as hex through the parent.
## Files touched
Palettes.java (new), Ui.java (theme overload), MainActivity.java (passes theme and changes), Settings.java (Colour theme row, swatches, Customise page, colour sliders), L3.java (strings), Palette1055Test, build.gradle, CHANGELOG.
## Design
- Pref "palette" ("Default" keeps the old look, nothing changes for anyone who does not pick one).
- Dark mode: background shade 1, surface and cards blend shades 1 to 2, text shade 6, accent shade 5. Light mode: background shade 6, text shade 1, accent shade 2. Button text on the accent is whichever of near-black or white reads better.
- Customise: seven colours (Background, Surface, Cards, Text, Soft text, Lines, Accent) with the existing slider style. Saved per theme and per light or dark mode (pref palOv_<theme>_<d|l>_<n>). Reset clears both modes.
- Picking an accent or a custom accent sets the theme back to Default.
- Pure black in dark mode still works with a theme.
## Checks
- Test: exact hex of all 60 shades, contrast of text on background and surface at 7:1 or more, soft text 4.5:1, button text 4.5:1, accent against background 3:1 or more, for all 10 themes in both modes. Default colours unchanged. Changes saved per theme and mode, reset works.
## NOT done
- Not every screen was checked by eye (fixed colours such as charts and the pie colours are unchanged). The dock and toasts stay always-dark.
- Palette 01 to 10 only. Dragged or gradient glow styles from the screenshots are not reproduced, only the six colours.
- Customise edits colours only in the current light or dark mode; there is no export.
- Launcher icon colour does not follow the theme.
