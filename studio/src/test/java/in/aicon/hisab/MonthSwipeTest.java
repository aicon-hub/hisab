/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import java.time.YearMonth;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Swiping the ledger list moves the month: left to right is the previous month, right to left is the next one. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class MonthSwipeTest {
 private static void swipe(android.view.View v, float x0, float x1) {
  long t = SystemClock.uptimeMillis();
  v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x0, 200, 0));
  for (int i = 1; i <= 6; i++) v.dispatchTouchEvent(MotionEvent.obtain(t, t + i * 10, MotionEvent.ACTION_MOVE, x0 + (x1 - x0) * i / 6, 205, 0));
  v.dispatchTouchEvent(MotionEvent.obtain(t, t + 80, MotionEvent.ACTION_UP, x1, 205, 0));
 }
 @Test public void swipeRightGoesToPreviousMonthAndLeftToNext() throws Exception {
  MainActivity a = ShotTest.start(false); a.tab = 1; a.refresh(); YearMonth start = a.ledgerMonth;
  SwipeScroll s = (SwipeScroll) a.tabHost.getChildAt(0); s.layout(0, 0, 1000, 2000);
  swipe(s, 100, 700); assertEquals(start.minusMonths(1), a.ledgerMonth);
  s = (SwipeScroll) a.tabHost.getChildAt(0); s.layout(0, 0, 1000, 2000);
  swipe(s, 700, 100); assertEquals(start, a.ledgerMonth);
 }
 @Test public void aShortOrVerticalMoveDoesNotChangeTheMonth() throws Exception {
  MainActivity a = ShotTest.start(false); a.tab = 1; a.refresh(); YearMonth start = a.ledgerMonth;
  SwipeScroll s = (SwipeScroll) a.tabHost.getChildAt(0); s.layout(0, 0, 1000, 2000);
  swipe(s, 400, 440); assertEquals(start, a.ledgerMonth);
 }
 @Test public void swipeStartingOnATappableRowThatBlocksInterceptionStillMovesTheMonth() throws Exception {
  MainActivity a = ShotTest.start(false); a.tab = 1; a.refresh(); YearMonth start = a.ledgerMonth;
  SwipeScroll s = (SwipeScroll) a.tabHost.getChildAt(0); s.layout(0, 0, 1000, 2000);
  android.widget.LinearLayout col = (android.widget.LinearLayout) s.getChildAt(0);
  android.view.View row = new android.view.View(a); row.setClickable(true);
  row.setOnTouchListener((v, e) -> { if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true); return false; });
  col.addView(row, 0, new android.widget.LinearLayout.LayoutParams(1000, 600)); col.measure(android.view.View.MeasureSpec.makeMeasureSpec(1000, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(2000, android.view.View.MeasureSpec.AT_MOST)); col.layout(0, 0, 1000, 2000);
  swipe(s, 100, 700); assertEquals(start.minusMonths(1), a.ledgerMonth);
 }
 @Test public void aTapOnARowStillClicks() throws Exception {
  MainActivity a = ShotTest.start(false); a.tab = 1; a.refresh();
  SwipeScroll s = (SwipeScroll) a.tabHost.getChildAt(0); s.layout(0, 0, 1000, 2000); s.onSwipe = d -> fail("a tap is not a swipe");
  long t = SystemClock.uptimeMillis(); s.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 300, 300, 0)); s.dispatchTouchEvent(MotionEvent.obtain(t, t + 40, MotionEvent.ACTION_UP, 302, 301, 0));
 }
 @Test public void insightsSwipeMovesMonthAndYearScopeMovesAYear() throws Exception {
  MainActivity a = ShotTest.start(false); a.tab = 3; a.refresh(); YearMonth start = a.insightMonth;
  SwipeScroll s = (SwipeScroll) a.tabHost.getChildAt(0); s.layout(0, 0, 1000, 2000);
  swipe(s, 100, 700); assertEquals(start.minusMonths(1), a.insightMonth);
  a.db.setPref("pieScope", "year"); a.refresh(); YearMonth y = a.insightMonth;
  s = (SwipeScroll) a.tabHost.getChildAt(0); s.layout(0, 0, 1000, 2000);
  swipe(s, 700, 100); assertEquals(y.plusMonths(12), a.insightMonth);
 }
}
