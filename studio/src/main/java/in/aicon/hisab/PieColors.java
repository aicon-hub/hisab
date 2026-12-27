/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.*;
import android.widget.*;

/**
 * The colours of the By category pie slices, from the Linear Tech eight-colour palette. The user picks each slice
 * from the eight swatches; Reset goes back to the default set. Stored on the phone only.
 */
final class PieColors {
 private PieColors() { }

 static final int SLICES = 7;
 static final String PREF = "pieColors";
 /** The brand palette in order. Slices 1 to 7 start on the first seven. */
 static final int[] DEFAULTS = {0xFF6366F1, 0xFFEC4899, 0xFF14B8A6, 0xFFF97316, 0xFF84CC16, 0xFF38BDF8, 0xFFA855F7};
 /** The eight swatches a user can pick from, in order: Electric Indigo, Hot Magenta, Teal Mint, Vibrant Tangerine, Acid Chartreuse, Sky Laser, Neon Orchid, Cool Steel. */
 static final int[] CHOICES = {0xFF6366F1, 0xFFEC4899, 0xFF14B8A6, 0xFFF97316, 0xFF84CC16, 0xFF38BDF8, 0xFFA855F7, 0xFF64748B};
 /** The two inks an icon or checkmark can use on a swatch. */
 static final int INK_DARK = 0xFF0B0D0C, INK_LIGHT = 0xFFFFFFFF;

 /**
  * The seven slice colours in use. A saved colour is kept even when it is not one of the eight swatches any more, so a
  * colour chosen from an older palette survives an update instead of silently going back to the default. Only a value
  * that is not a colour at all falls back.
  */
 static int[] load(Store db) {
  int[] out = DEFAULTS.clone(); String[] parts = db.pref(PREF, "").split(",");
  for (int i = 0; i < Math.min(parts.length, SLICES); i++) {
   try { int c = (int) (0xFF000000L | Long.parseLong(parts[i].trim(), 16)); out[i] = c; } catch (NumberFormatException e) { out[i] = DEFAULTS[i]; }
  }
  return out;
 }

 /** True when the colour is one of the eight swatches the picker offers today. */
 static boolean isChoice(int c) { for (int x : CHOICES) if (x == c) return true; return false; }

 static void save(Store db, int[] colors) {
  StringBuilder b = new StringBuilder();
  for (int i = 0; i < SLICES; i++) { if (i > 0) b.append(','); b.append(String.format(java.util.Locale.US, "%06X", colors[i] & 0xFFFFFF)); }
  db.setPref(PREF, b.toString());
 }

 static void reset(Store db) { db.setPref(PREF, ""); }

 /** Whichever ink reads better on this colour: dark ink on the bright swatches, white on the dark ones. */
 static int inkOn(int bg) { return contrast(bg, INK_DARK) >= contrast(bg, INK_LIGHT) ? INK_DARK : INK_LIGHT; }

 /** WCAG contrast ratio, 1 to 21. */
 static double contrast(int a, int b) {
  double la = lum(a), lb = lum(b), hi = Math.max(la, lb), lo = Math.min(la, lb);
  return (hi + 0.05) / (lo + 0.05);
 }

 /** WCAG relative luminance of a colour. */
 static double lum(int c) {
  return 0.2126 * lin(((c >> 16) & 0xFF) / 255.0) + 0.7152 * lin(((c >> 8) & 0xFF) / 255.0) + 0.0722 * lin((c & 0xFF) / 255.0);
 }

 private static double lin(double v) { return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); }

 static void open(MainActivity a) {
  LinearLayout body = Sheets.sheetBody(a, L.t("Pie colours")); int[] cur = load(a.db);
  body.addView(Ui.text(a, "Pick the colour of each slice in By category. Slice 1 is your biggest category.", 13, Ui.muted, false), Ui.lpm(-1, -2, 0, 0, 0, 10));
  for (int s = 0; s < SLICES; s++) body.addView(row(a, cur, s));
  TextView reset = Ui.button(a, L.t("Reset colours"), false);
  Ui.tap(reset, () -> { reset(a.db); a.toast("Pie colours reset", null); Sheets.show(a, sheetAgain(a)); });
  body.addView(reset, Ui.lpm(-1, -2, 0, 14, 0, 0));
  Sheets.show(a, body);
 }

 private static View sheetAgain(MainActivity a) { LinearLayout b = Sheets.sheetBody(a, L.t("Pie colours")); int[] cur = load(a.db); for (int s = 0; s < SLICES; s++) b.addView(row(a, cur, s)); return b; }

 /** One slice: its name and the eight swatches. The swatch size comes from the sheet width, so all eight fit inside the margins on any phone. */
 private static View row(MainActivity a, int[] cur, int slice) {
  LinearLayout r = Ui.col(a); r.setPadding(0, Ui.dp(6), 0, Ui.dp(6));
  r.addView(Ui.text(a, L.t("Slice") + " " + (slice + 1), 13, Ui.muted, true));
  LinearLayout line = Ui.row(a);
  float availDp = a.getResources().getDisplayMetrics().widthPixels / Ui.density - 44;
  float gapDp = 8, sizeDp = Math.min(36, Math.max(22, (availDp - gapDp * CHOICES.length - 2) / CHOICES.length));
  int size = Ui.dp(sizeDp);
  for (int c : CHOICES) {
   TextView sw = Ui.text(a, c == cur[slice] ? "\u2713" : "", 15, inkOn(c), true);
   sw.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, size * 0.46f);
   sw.setGravity(Gravity.CENTER); sw.setBackground(Ui.shape(c, sizeDp / 2f));
   sw.setContentDescription(L.t("Slice") + " " + (slice + 1) + " " + Integer.toHexString(c & 0xFFFFFF));
   Ui.tap(sw, () -> { cur[slice] = c; save(a.db, cur); mark(line, c); });
   line.addView(sw, Ui.lpm(size, size, 0, 6, gapDp, 0));
  }
  r.addView(line); return r;
 }

 private static void mark(LinearLayout line, int chosen) {
  for (int i = 0; i < line.getChildCount(); i++) {
   TextView t = (TextView) line.getChildAt(i);
   t.setText(CHOICES[i] == chosen ? "\u2713" : "");
   t.setTextColor(inkOn(CHOICES[i]));
  }
 }
}
