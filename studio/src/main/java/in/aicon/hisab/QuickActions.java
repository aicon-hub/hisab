/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.Gravity;
import android.view.View;
import android.widget.*;

/**
 * What a long press on the plus opens: the four ways to start an entry that are not "type it", thrown out in a
 * circle around the plus. A tap on the plus still opens the entry sheet, exactly as before.
 *
 * The ring is drawn in the same order he reads the circle: speak at the top left, then photo, income, transfer,
 * each item sliding out of the plus and settling with a small overshoot.
 */
final class QuickActions {
 private QuickActions() {}

 static final int RADIUS_DP = 140, ITEM_W_DP = 84;
 /** Screen angles in degrees, 0 pointing right and -90 pointing up, so the four sit above the plus in an arc. */
 static final double[] ANGLES = {-150, -110, -70, -30};
 static final String[] ICONS = {"mic", "bills", "coin", "swap"};
 static final String[] TITLES = {"Speak it", "Photo", "Income", "Transfer"};

 static void open(final MainActivity a) {
  Hints.dismissPlus(a);
  close(a);
  final FrameLayout layer = new FrameLayout(a); layer.setTag("quickWheel");
  View scrim = new View(a); scrim.setTag("quickScrim");
  scrim.setBackgroundColor(0x66000000);
  scrim.setOnClickListener(v -> close(a));
  layer.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

  int[] pl = new int[2], rl = new int[2];
  if (a.dockPlus != null) a.dockPlus.getLocationOnScreen(pl);
  a.root.getLocationOnScreen(rl);
  final float cx = a.dockPlus == null ? a.root.getWidth() / 2f : pl[0] - rl[0] + a.dockPlus.getWidth() / 2f;
  final float cy = a.dockPlus == null ? a.root.getHeight() - Ui.dp(64) : pl[1] - rl[1] + a.dockPlus.getHeight() / 2f;

  for (int i = 0; i < TITLES.length; i++) {
   final int idx = i;
   LinearLayout item = Ui.col(a); item.setGravity(Gravity.CENTER_HORIZONTAL);
   FrameLayout circle = Ui.badge(a, ICONS[i], 52, Ui.surface, Ui.ink);
   item.addView(circle, Ui.lpm(Ui.dp(52), Ui.dp(52), 0, 0, 0, 0));
   TextView label = Ui.text(a, L.t(TITLES[i]), 11.5f, Ui.ink, true);
   label.setGravity(Gravity.CENTER); label.setSingleLine(true);
   label.setPadding(0, Ui.dp(6), 0, 0);
   item.addView(label, Ui.lpm(-1, -2, 0, 0, 0, 0));
   item.setContentDescription(L.t(TITLES[i]));
   item.setTag("quick" + TITLES[i]);

   FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(ITEM_W_DP), -2);
   double rad = Math.toRadians(ANGLES[i]);
   lp.leftMargin = Math.round(cx + Ui.dp(RADIUS_DP) * (float) Math.cos(rad) - Ui.dp(ITEM_W_DP) / 2f);
   lp.topMargin = Math.round(cy + Ui.dp(RADIUS_DP) * (float) Math.sin(rad) - Ui.dp(26));
   layer.addView(item, lp);

   Ui.tap(item, () -> { close(a); act(a, idx); });

   if (Ui.motion(item)) {
    item.setScaleX(0.3f); item.setScaleY(0.3f); item.setAlpha(0f);
    item.animate().scaleX(1f).scaleY(1f).alpha(1f).setStartDelay(30L * i).setDuration(260)
     .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
   }
  }
  a.root.addView(layer, new FrameLayout.LayoutParams(-1, -1));
  a.quickWheel = layer;
 }

 /** Speak it, Photo, Income, Transfer, in the order they sit on the ring. */
 private static void act(MainActivity a, int i) {
  switch (i) {
   case 0: Voice.tap(a, text -> a.runOnUiThread(() -> EntrySheet.openHeard(a, text)), null); break;
   case 1: BillScan.open(a); break;
   case 2: a.openEntry("income", null); break;
   default: a.openEntry("transfer", null); break;
  }
 }

 static void close(MainActivity a) {
  if (a.quickWheel == null) return;
  View v = a.quickWheel; a.quickWheel = null;
  if (v.getParent() instanceof android.view.ViewGroup) ((android.view.ViewGroup) v.getParent()).removeView(v);
 }
}
