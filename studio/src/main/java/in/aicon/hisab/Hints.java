/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.Gravity;
import android.view.View;
import android.widget.*;

/**
 * One-line hints that teach a gesture the first time. A hint takes its own space above the dock, so it never
 * covers an entry, and it is gone for good once he has used the gesture or dismissed it.
 */
final class Hints {
 private Hints() {}
 static final String PLUS = "plusActions";
 static final String PREF = "hint:";

 static boolean seen(MainActivity a, String key) { return a.db.flag(PREF + key, false); }

 /** The plus hint: one line that sits in the home page itself, between the quick actions and Coming up, so it
  * scrolls with the page and can never cover an entry. */
 static View plusStrip(final MainActivity a) {
  if (seen(a, PLUS) || a.hintStrip != null) return null;
  LinearLayout strip = Ui.row(a); strip.setGravity(Gravity.CENTER_VERTICAL);
  strip.setBackground(Ui.shape(Ui.surface2, 18));
  strip.setPadding(Ui.dp(14), Ui.dp(10), Ui.dp(8), Ui.dp(10));
  strip.setTag("hintStrip");
  strip.addView(Ui.icon(a, "plus", 16, Ui.muted), Ui.lpm(Ui.dp(16), Ui.dp(16), 0, 0, 10, 0));
  TextView t = Ui.text(a, L.t("Long press + for quick actions"), 12.5f, Ui.ink, false);
  t.setSingleLine(true); t.setEllipsize(android.text.TextUtils.TruncateAt.END);
  strip.addView(t, Ui.weight(1));
  FrameLayout x = Ui.badge(a, "close", 26, 0, Ui.muted);
  x.setContentDescription(L.t("Close"));
  strip.addView(x, Ui.lpm(Ui.dp(26), Ui.dp(26), 8, 0, 0, 0));
  Ui.tap(x, () -> dismissPlus(a));
  a.hintStrip = strip;
  return strip;
 }

 /** Nothing floats over the page any more; the strip is drawn by the home page itself. */
 static void showPlus(MainActivity a) { }

 /** Used or closed: it fades, and the preference keeps it from ever coming back. */
 static void dismissPlus(final MainActivity a) {
  a.db.setPref(PREF + PLUS, "1");
  final View v = a.hintStrip;
  a.hintStrip = null;
  if (v != null && v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v);
  a.refresh();
 }

 /** Gives the page a bottom margin of its own, so the strip sits in space the page does not use. */
 private static void setPageRoom(MainActivity a, int px) {
  if (a.tabHost == null) return;
  android.view.ViewGroup.LayoutParams lp = a.tabHost.getLayoutParams();
  if (!(lp instanceof android.widget.FrameLayout.LayoutParams)) return;
  ((android.widget.FrameLayout.LayoutParams) lp).bottomMargin = px;
  a.tabHost.setLayoutParams(lp);
 }
}
