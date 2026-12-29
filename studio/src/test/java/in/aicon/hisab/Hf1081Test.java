/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The convenience taps of 1.0.81: a number opens its detail, and a double tap on the big number hides amounts. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Hf1081Test {
 MainActivity a;
 @Before public void start() throws Exception { a = ShotTest.start(false); a.db.setPref("hideAll", "0"); }

 private static View byTag(View v, String tag) {
  if (tag.equals(v.getTag())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = byTag(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; }
  return null;
 }

 @Test public void tappingTheMonthNumbersOpensTheMonthDetail() throws Exception {
  a.refresh(); a.tab = 0;
  View spent = byTag(a.tabHost, "statTap"); assertNotNull("the month stats are tappable", spent);
  spent.performClick();
  assertEquals("the tap lands on Insights", 3, a.tab);
 }

 @Test public void theWeekLineOpensTheSameDetail() throws Exception {
  Store.Tx t = HomePage.parse(a.db, "tea 40"); assertNotNull(t); a.db.save(t);
  a.tab = 0; a.refresh();
  View line = byTag(a.tabHost, "weekLine"); assertNotNull("the seven-day line is there", line);
  line.performClick();
  assertEquals(3, a.tab);
 }

 @Test public void aDoubleTapOnTheBigNumberHidesAndShowsTheAmounts() throws Exception {
  a.tab = 0; a.refresh();
  View amt = byTag(a.tabHost, "heroAmount"); assertNotNull(amt);
  assertFalse("amounts start visible", a.db.flag("hideAll", false));
  amt.performClick(); amt.performClick();
  assertTrue("a double tap hides them", a.db.flag("hideAll", false));
  a.refresh(); amt = byTag(a.tabHost, "heroAmount"); assertNotNull(amt);
  amt.performClick(); amt.performClick();
  assertFalse("and a second double tap shows them again", a.db.flag("hideAll", false));
 }
}
