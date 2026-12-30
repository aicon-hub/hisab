/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The plus: a tap adds an entry, a long press throws the four other ways out in a circle around it, and the
 *  hint that says so is shown once. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class QuickActionsTest {

 private static MainActivity app() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics(); a.build();
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  return a;
 }

 private static View tagged(View v, String tag) {
  if (tag.equals(v.getTag())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = tagged(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; }
  return null;
 }

 private static View byDescription(View v, String d) {
  if (d.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = byDescription(((ViewGroup) v).getChildAt(i), d); if (r != null) return r; }
  return null;
 }

 /** 1. The long press opens a ring of exactly four actions, in a circle around the plus, not a column. */
 @Test public void longPressOpensTheFourActionsInACircleAroundThePlus() throws Exception {
  MainActivity a = app();
  View plus = byDescription(a.root, L.t("Add entry"));
  assertNotNull("the dock has its plus", plus);
  plus.performLongClick();

  assertNotNull("the ring opened", a.quickWheel);
  assertTrue("it is not a bottom sheet", a.layers.isEmpty());
  List<int[]> centres = new ArrayList<>();
  for (String tag : new String[]{"quickSpeak it", "quickPhoto", "quickIncome", "quickTransfer"}) {
   View item = tagged(a.root, tag);
   assertNotNull(tag, item);
   FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) item.getLayoutParams();
   centres.add(new int[]{lp.leftMargin + Ui.dp(QuickActions.ITEM_W_DP) / 2, lp.topMargin + Ui.dp(26)});
  }
  /* All four sit above the plus, at about the same distance from it: a ring, not a row or a column. */
  int[] pl = new int[2], rl = new int[2];
  plus.getLocationOnScreen(pl); a.root.getLocationOnScreen(rl);
  int px = pl[0] - rl[0] + plus.getWidth() / 2, py = pl[1] - rl[1] + plus.getHeight() / 2;
  Set<Integer> xs = new HashSet<>();
  double min = 1e9, max = 0;
  for (int[] c : centres) {
   assertTrue("item above the plus", c[1] < py);
   xs.add(c[0]);
   double d = Math.hypot(c[0] - px, c[1] - py);
   min = Math.min(min, d); max = Math.max(max, d);
  }
  assertEquals("four different places across the arc", 4, xs.size());
  assertTrue("all about one radius from the plus: " + min + " to " + max, max - min < Ui.dp(24));
  assertTrue("and that radius is the ring's", min > Ui.dp(80) && max < Ui.dp(200));
 }

 /** 2. Income and Transfer open the entry sheet in that kind, not as an expense. */
 @Test public void incomeAndTransferOpenTheirOwnKinds() throws Exception {
  MainActivity a = app();
  byDescription(a.root, L.t("Add entry")).performLongClick();
  tagged(a.root, "quickIncome").performClick();
  assertNull("the ring closes behind the action", a.quickWheel);
  assertEquals("the entry sheet opened", 1, a.layers.size());
  assertEquals("as income", "income", a.layers.get(a.layers.size() - 1).draft.kind);

  a.closeAll();
  byDescription(a.root, L.t("Add entry")).performLongClick();
  tagged(a.root, "quickTransfer").performClick();
  assertEquals("as a transfer", "transfer", a.layers.get(a.layers.size() - 1).draft.kind);
 }

 /** 3. A tap outside the ring, or Back, closes it and does nothing else. */
 @Test public void tappingOutsideOrBackClosesTheRing() throws Exception {
  MainActivity a = app();
  byDescription(a.root, L.t("Add entry")).performLongClick();
  assertNotNull(a.quickWheel);
  tagged(a.root, "quickScrim").performClick();
  assertNull("a tap outside closes it", a.quickWheel);
  assertTrue("and opens nothing", a.layers.isEmpty());

  byDescription(a.root, L.t("Add entry")).performLongClick();
  assertNotNull(a.quickWheel);
  a.onBackPressed();
  assertNull("Back closes it", a.quickWheel);
  assertTrue("and stays on the page", a.layers.isEmpty());
 }

 /** 4. The hint shows once, takes its own space above the dock, and never comes back after it is closed. */
 @Test public void theHintShowsOnceAndNeverComesBack() throws Exception {
  MainActivity a = app();
  a.db.setPref(Hints.PREF + Hints.PLUS, "0"); a.build();
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  View strip = tagged(a.root, "hintStrip");
  assertNotNull("the hint is shown the first time", strip);
  /* Since the redesign the strip is a row in the home page itself: it scrolls, so it covers nothing, and the page
     needs no reserved space of its own. */
  boolean inPage = false;
  for (View p = strip; p != null; ) { android.view.ViewParent vp = p.getParent(); if (vp == a.tabHost) { inPage = true; break; } if (!(vp instanceof View)) break; p = (View) vp; }
  assertTrue("the hint sits inside the page, so it scrolls with it", inPage);
  assertFalse("it is not floating over the page", strip.getParent() == a.root);

  Hints.dismissPlus(a);
  org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS);
  assertNull("it is gone once closed", tagged(a.root, "hintStrip"));
  assertTrue("and it is remembered as seen", a.db.flag(Hints.PREF + Hints.PLUS, false));

  a.build();
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertNull("a later start does not bring it back", tagged(a.root, "hintStrip"));
 }

 /** 5. Using the ring counts as having learned the gesture, so the hint goes. */
 @Test public void usingAQuickActionDismissesTheHint() throws Exception {
  MainActivity a = app();
  a.db.setPref(Hints.PREF + Hints.PLUS, "0"); a.build();
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertNotNull(tagged(a.root, "hintStrip"));
  byDescription(a.root, L.t("Add entry")).performLongClick();
  org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS);
  assertTrue("the gesture was used", a.db.flag(Hints.PREF + Hints.PLUS, false));
  assertNull(tagged(a.root, "hintStrip"));
 }

 private static int pageRoom(MainActivity a) {
  android.view.ViewGroup.LayoutParams lp = a.tabHost.getLayoutParams();
  return lp instanceof FrameLayout.LayoutParams ? ((FrameLayout.LayoutParams) lp).bottomMargin : 0;
 }
}
