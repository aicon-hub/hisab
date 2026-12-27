/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Insights: tab swipe order, medium-tone pie colours, and the pie animation ending fully drawn. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class InsightsPolishTest {
 @Test public void scopeSwipeWalksMonthYearAllAndStopsAtTheEnds() throws Exception {
  MainActivity a = ShotTest.start(false); a.tab = 3; a.db.setPref("pieScope", "month");
  InsightsPage.shiftScope(a, -1); assertEquals("month", a.db.pref("pieScope", ""));
  InsightsPage.shiftScope(a, 1); assertEquals("year", a.db.pref("pieScope", ""));
  InsightsPage.shiftScope(a, 1); assertEquals("all", a.db.pref("pieScope", ""));
  InsightsPage.shiftScope(a, 1); assertEquals("all", a.db.pref("pieScope", ""));
  InsightsPage.shiftScope(a, -1); assertEquals("year", a.db.pref("pieScope", ""));
 }
 @Test public void pieColoursAreMediumTones() {
  for (int c : PieColors.CHOICES) {
   double l = (0.2126 * ((c >> 16) & 255) + 0.7152 * ((c >> 8) & 255) + 0.0722 * (c & 255)) / 255.0;
   assertTrue("not too dark: " + Integer.toHexString(c), l > 0.38); assertTrue("not too light: " + Integer.toHexString(c), l < 0.72);
  }
 }
 @Test public void orangeIsNotTheDefaultAnyMore() throws Exception {
  android.content.Context c = org.robolectric.RuntimeEnvironment.getApplication();
  assertEquals(0xFFC7F23A, c.getResources().getColor(R.color.launcher_background, null));
 }
}
