/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

/** The 1.0.58 full-screen bug: a bare View (LensView) measured AT_MOST inside a wrap-content
 *  FrameLayout reported the whole screen height, so the dock and every frost sheet ballooned
 *  over the page. These checks pin the dock and sheet bounds so it cannot come back. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class FrostLayoutTest {

 static void lay(MainActivity a) {
  View v = a.getWindow().getDecorView(); int w = 1080, h = 2340;
  v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY)); v.layout(0, 0, w, h);
 }

 @Test public void dockWrapsAndHugsTheBottom() throws Exception {
  Assert.assertEquals(Frost.TIER_LENS, Frost.tier(35, false, true));
  MainActivity a = ShotTest.startGlass(false);
  lay(a);
  Assert.assertNotNull(a.dock);
  Assert.assertTrue("dock frost is active on sdk 35", a.dockFrost != null);
  Assert.assertTrue("dock wraps its row, not the screen: " + a.dock.getHeight(), a.dock.getHeight() > 0 && a.dock.getHeight() < Ui.dp(150));
  Assert.assertTrue("dock hugs the bottom: " + a.dock.getBottom(), a.dock.getBottom() > 2340 - Ui.dp(150) - Ui.dp(60));
  Assert.assertEquals(View.VISIBLE, a.dock.getVisibility());
  Assert.assertEquals("frost fills the wrapped dock", a.dock.getHeight(), a.dockFrost.getHeight());
 }

 @Test public void pageContentIsNotCoveredByTheDock() throws Exception {
  MainActivity a = ShotTest.start(false);
  lay(a);
  Assert.assertTrue(a.tabHost.getChildCount() > 0);
  View page = a.tabHost.getChildAt(0);
  Assert.assertTrue("page fills the host", page.getHeight() >= a.tabHost.getHeight() - 1);
  Assert.assertTrue("dock covers less than a third of the screen", a.dock.getHeight() < 2340 / 3);
 }

 @Test public void frostSheetWrapsItsContent() throws Exception {
  MainActivity a = ShotTest.startGlass(false);
  a.openEntry("expense", null);
  lay(a);
  MainActivity.Layer l = a.layers.get(a.layers.size() - 1);
  Assert.assertTrue(l.sheet);
  Assert.assertNotNull("sheet frost is active on sdk 35", l.frost);
  Assert.assertTrue("sheet panel wraps content, not the screen: " + l.panel.getHeight(), l.panel.getHeight() > 0 && l.panel.getHeight() < 2340 - Ui.dp(40));
  Assert.assertTrue("sheet sits at the bottom", l.panel.getBottom() > 2340 - Ui.dp(40));
  Assert.assertEquals("frost fills the wrapped sheet", l.panel.getHeight(), l.frost.getHeight());
 }

 @Test public void frostViewMeasureIsZeroInTheWrapPass() throws Exception {
  MainActivity a = ShotTest.start(false);
  Glass.FrostView f = new Glass.FrostView(a, Frost.TIER_LENS, 34, false, false);
  f.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.AT_MOST));
  Assert.assertEquals("a frost surface alone asks for no space in a wrap pass", 0, f.getMeasuredHeight());
 }
}
