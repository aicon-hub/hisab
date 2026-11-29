package in.aicon.hisab;

import android.view.*;
import android.widget.*;

/** The colours of the By category pie slices. The user picks each one from a palette of medium tones; Reset goes back to the default set. Stored on the phone only. */
final class PieColors {
 private PieColors() { }

 static final int SLICES = 7;
 static final String PREF = "pieColors";
 /** Default slice colours, medium tone. */
 static final int[] DEFAULTS = {0xFF4F8EF7, 0xFFEE6F6A, 0xFF3DB88A, 0xFFF0A23C, 0xFF9A7BE8, 0xFF2FB3C6, 0xFFE46AA5};
 /** What a user can pick from. */
 static final int[] CHOICES = {0xFF4F8EF7, 0xFFEE6F6A, 0xFF3DB88A, 0xFFF0A23C, 0xFF9A7BE8, 0xFF2FB3C6, 0xFFE46AA5, 0xFF8FBF2A, 0xFFEA7B3C, 0xFF7A8BA3, 0xFF6C74E0, 0xFFB5835A};

 /** The seven slice colours in use. Falls back to the defaults for anything missing or unreadable. */
 static int[] load(Store db) {
  int[] out = DEFAULTS.clone(); String[] parts = db.pref(PREF, "").split(",");
  for (int i = 0; i < Math.min(parts.length, SLICES); i++) {
   try { int c = (int) (0xFF000000L | Long.parseLong(parts[i].trim(), 16)); if (isChoice(c)) out[i] = c; } catch (NumberFormatException e) { out[i] = DEFAULTS[i]; }
  }
  return out;
 }

 private static boolean isChoice(int c) { for (int x : CHOICES) if (x == c) return true; return false; }

 static void save(Store db, int[] colors) {
  StringBuilder b = new StringBuilder();
  for (int i = 0; i < SLICES; i++) { if (i > 0) b.append(','); b.append(String.format(java.util.Locale.US, "%06X", colors[i] & 0xFFFFFF)); }
  db.setPref(PREF, b.toString());
 }

 static void reset(Store db) { db.setPref(PREF, ""); }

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

 private static View row(MainActivity a, int[] cur, int slice) {
  LinearLayout r = Ui.col(a); r.setPadding(0, Ui.dp(6), 0, Ui.dp(6));
  r.addView(Ui.text(a, L.t("Slice") + " " + (slice + 1), 13, Ui.muted, true));
  HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout line = Ui.row(a); hs.addView(line);
  for (int c : CHOICES) {
   TextView sw = Ui.text(a, c == cur[slice] ? "\u2713" : "", 15, 0xFFFFFFFF, true); sw.setGravity(Gravity.CENTER); sw.setBackground(Ui.shape(c, 18));
   sw.setContentDescription(L.t("Slice") + " " + (slice + 1) + " " + Integer.toHexString(c & 0xFFFFFF));
   Ui.tap(sw, () -> { cur[slice] = c; save(a.db, cur); mark(line, c); });
   line.addView(sw, Ui.lpm(Ui.dp(36), Ui.dp(36), 0, 6, 10, 0));
  }
  r.addView(hs); return r;
 }

 private static void mark(LinearLayout line, int chosen) {
  for (int i = 0; i < line.getChildCount(); i++) ((TextView) line.getChildAt(i)).setText(CHOICES[i] == chosen ? "\u2713" : "");
 }
}
