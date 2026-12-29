/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The plus: a tap adds an entry, a long press offers the four other ways, and the hint that says so is shown once. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class QuickActionsTest {

 private static MainActivity app() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics(); a.build();
  /* The hint is added after the dock is laid out, so the posted work has to run. */
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  return a;
 }

 private static View tagged(View v, String tag) {
  if (tag.equals(v.getTag())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = tagged(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; }
  return null;
 }

 private static int pageRoom(MainActivity a) {
  android.view.ViewGroup.LayoutParams lp = a.tabHost.getLayoutParams();
  return lp instanceof android.widget.FrameLayout.LayoutParams ? ((android.widget.FrameLayout.LayoutParams) lp).bottomMargin : 0;
 }

 private static View byDescription(View v, String d) {
  if (d.contentEquals(v.getContentDescription() == null ? "" : v.getContentDescription())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = byDescription(((ViewGroup) v).getChildAt(i), d); if (r != null) return r; }
  return null;
 }

 /** 1. The long press offers exactly the four actions, and the tap is untouched. */
 @Test public void longPressOffersTheFourActionsAndTapStillAddsAnEntry() throws Exception {
  MainActivity a = app();
  View plus = byDescription(a.root, L.t("Add entry"));
  assertNotNull("the dock has its plus", plus);

  plus.performLongClick();
  assertEquals("the quick actions opened", 1, a.layers.size());
  for (String tag : new String[]{"quickSpeak it", "quickPhoto", "quickIncome", "quickTransfer"}) assertNotNull(tag, tagged(a.root, tag));

  a.closeAll();
  plus.performClick();
  assertEquals("a tap still opens the entry sheet", 1, a.layers.size());
 }

 /** 2. Income and Transfer open the entry sheet in that kind, not as an expense. */
 @Test public void incomeAndTransferOpenTheirOwnKinds() throws Exception {
  MainActivity a = app();
  byDescription(a.root, L.t("Add entry")).performLongClick();
  tagged(a.root, "quickIncome").performClick();
  assertEquals("the entry sheet opened", 1, a.layers.size());
  assertEquals("as income", "income", a.layers.get(a.layers.size() - 1).draft.kind);

  a.closeAll();
  byDescription(a.root, L.t("Add entry")).performLongClick();
  tagged(a.root, "quickTransfer").performClick();
  assertEquals("as a transfer", "transfer", a.layers.get(a.layers.size() - 1).draft.kind);
 }

 /** 3. The hint shows once, takes its own space above the dock, and never comes back after it is closed. */
 @Test public void theHintShowsOnceAndNeverComesBack() throws Exception {
  MainActivity a = app();
  /* Another test in this class may already have used the gesture; this one starts as a fresh install. */
  a.db.setPref(Hints.PREF + Hints.PLUS, "0"); a.build();
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  View strip = tagged(a.root, "hintStrip");
  assertNotNull("the hint is shown the first time", strip);
  int withHint = pageRoom(a);
  assertTrue("the page ends above it, so no entry is covered: " + withHint, withHint >= Ui.dp(40));

  Hints.dismissPlus(a);
  org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS);
  assertNull("it is gone once closed", tagged(a.root, "hintStrip"));
  assertTrue("and it is remembered as seen", a.db.flag(Hints.PREF + Hints.PLUS, false));
  assertEquals("and the page gets its space back", 0, pageRoom(a));

  a.build();
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertNull("a later start does not bring it back", tagged(a.root, "hintStrip"));
 }

 /** 4. Using a quick action counts as having learned the gesture, so the hint goes. */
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
}
