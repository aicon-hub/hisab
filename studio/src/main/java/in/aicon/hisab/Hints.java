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

 /** The plus hint: one line, under the dock's own place, until he long-presses the plus or closes it. */
 static void showPlus(final MainActivity a) {
  if (seen(a, PLUS) || a.hintStrip != null || a.dock == null) return;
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

  FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
  lp.leftMargin = Ui.dp(20); lp.rightMargin = Ui.dp(20);
  lp.bottomMargin = Ui.dp(14) + a.bottomInset + Ui.dp(78);
  a.root.addView(strip, lp);
  a.hintStrip = strip;
  /* The page ends above the strip rather than running under it, so no entry is ever hidden by a hint. */
  /* The page is rebuilt by the refresh, so the room for the strip is given after it, and again once it has a height. */
  a.refresh();
  setPageRoom(a, Ui.dp(62));
  if (a.tabHost != null) a.tabHost.post(() -> setPageRoom(a, Ui.dp(62)));
 }

 /** Used or closed: it fades, and the preference keeps it from ever coming back. */
 static void dismissPlus(final MainActivity a) {
  a.db.setPref(PREF + PLUS, "1");
  final View v = a.hintStrip;
  if (v == null) return;
  a.hintStrip = null;
  setPageRoom(a, 0);
  if (Ui.motion(v)) v.animate().alpha(0f).setDuration(180).withEndAction(() -> { if (v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v); a.refresh(); }).start();
  else { if (v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v); a.refresh(); }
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
