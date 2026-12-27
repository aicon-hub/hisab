/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.content.Context;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Stage 4 part 2: touch targets and font scale. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Stage4bTest {
 @Test public void padMathReachesMinimum() {
  assertEquals(0, TouchPad.pad(48, 48)); assertEquals(0, TouchPad.pad(60, 48));
  assertEquals(5, TouchPad.pad(38, 48)); assertEquals(1, TouchPad.pad(47, 48));
 }

 @Test public void smallTapViewGetsWiderTouchArea() {
  Context c = RuntimeEnvironment.getApplication();
  LinearLayout parent = new LinearLayout(c);
  {
   TextView small = new TextView(c); parent.addView(small, new LinearLayout.LayoutParams(Ui.dp(30), Ui.dp(30)));
   Ui.tap(small, () -> { });
   parent.measure(android.view.View.MeasureSpec.makeMeasureSpec(Ui.dp(300), android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(Ui.dp(300), android.view.View.MeasureSpec.EXACTLY));
   parent.layout(0, 0, Ui.dp(300), Ui.dp(300));
   TouchPad.widen(small);
   assertTrue(parent.getTouchDelegate() instanceof TouchPad);
   assertEquals(1, ((TouchPad) parent.getTouchDelegate()).count());
  }
 }

 @Test public void bigTapViewIsLeftAlone() {
  Context c = RuntimeEnvironment.getApplication();
  LinearLayout parent = new LinearLayout(c); TextView big = new TextView(c);
  parent.addView(big, new LinearLayout.LayoutParams(Ui.dp(60), Ui.dp(52)));
  parent.measure(android.view.View.MeasureSpec.makeMeasureSpec(Ui.dp(300), android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(Ui.dp(300), android.view.View.MeasureSpec.EXACTLY));
  parent.layout(0, 0, Ui.dp(300), Ui.dp(300)); TouchPad.widen(big);
  assertNull(parent.getTouchDelegate());
 }

 @Test public void textFollowsAndroidFontScale() {
  Context c = RuntimeEnvironment.getApplication();
  Ui.theme(c, false, false, "Lime", "", 1f, 0);
  float base = Ui.text(c, "Hello", 14, 0xFF000000, false).getTextSize();
  RuntimeEnvironment.setFontScale(2f);
  Context c2 = c.createConfigurationContext(c.getResources().getConfiguration());
  float big = Ui.text(c2, "Hello", 14, 0xFF000000, false).getTextSize();
  RuntimeEnvironment.setFontScale(1f);
  assertTrue("base " + base + " big " + big, big > base * 1.8f);
 }

 /** Builds the real screens with 20,000 invented rows and records how long each takes. */
 @Test public void screensWithTwentyThousandRows() throws Exception {
  MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  Db d = a.db.getWritableDatabase(); d.beginTransaction();
  try {
   for (int i = 0; i < 20000; i++) {
    String day = String.format("2026-%02d-%02d", 1 + (i % 11), 1 + (i % 28));
    d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(?,?,?,?,0,?,?,0,0,'')", new Object[]{i % 9 == 0 ? "income" : "expense", 10000L + i, day, 1 + (i % 3), 1 + (i % 8), "invented row " + (i % 200)});
   }
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
  StringBuilder rep = new StringBuilder("Screens with 20,000 invented rows, JVM (not a phone)\n");
  Runnable[] shows = {() -> a.showTab(0, false), () -> a.showTab(1, false), () -> a.showTab(2, false), () -> a.showTab(3, false), () -> a.showTab(4, false), () -> YearReport.open(a), () -> NetWorth.open(a)};
  String[] names = {"tab0", "tab1", "tab2", "tab3", "tab4", "YearReport", "NetWorth"};
  for (int i = 0; i < shows.length; i++) {
   long t0 = System.nanoTime(); shows[i].run(); long ms = (System.nanoTime() - t0) / 1_000_000;
   rep.append(names[i]).append(" ").append(ms).append(" ms\n");
  }
  java.nio.file.Files.write(java.nio.file.Paths.get("/tmp/timing-screens.txt"), rep.toString().getBytes("UTF-8"));
 }

 static void collect(android.view.View v, String needle, java.util.List<android.view.View> out) {
  if (v instanceof TextView && ((TextView) v).getText().toString().contains(needle)) out.add(v);
  if (v instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) collect(((android.view.ViewGroup) v).getChildAt(i), needle, out);
 }

 @Test public void ledgerShowsOnePageThenMore() {
  MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics();
  String ym = a.ledgerMonth.toString(); Db d = a.db.getWritableDatabase(); d.beginTransaction();
  try {
   for (int i = 0; i < 400; i++) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',?,?,1,0,1,?,0,0,'')", new Object[]{10000L + i, ym + "-" + String.format("%02d", 1 + (i % 28)), "invented " + i});
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
  a.ledgerShow = LedgerPage.PAGE; a.ledgerKey = ""; a.showTab(1, false);
  java.util.List<android.view.View> found = new java.util.ArrayList<>(); collect(a.root, "Showing 150 of 400", found);
  assertEquals(1, found.size());
  found.clear(); collect(a.root, "Show more entries", found); assertEquals(1, found.size());
  found.get(0).performClick();
  found.clear(); collect(a.root, "Showing 300 of 400", found); assertEquals(1, found.size());
  a.ledgerMonth = a.ledgerMonth.minusMonths(1); a.refresh();
  assertEquals(LedgerPage.PAGE, a.ledgerShow);
 }

 @Test public void swapKeepsOneScreenAndNoStackGrowth() {
  MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  YearReport.open(a); assertEquals(1, a.layers.size());
  for (int i = 0; i < 3; i++) a.swap(() -> YearReport.open(a));
  assertEquals("Back stack must not grow", 1, a.layers.size());
  assertFalse(a.instant);
  a.onBackPressed(); assertEquals(0, a.layers.size());
 }

 @Test public void swapFromSheetToSheetLeavesOne() {
  MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  LedgerPage.filterSheet(a); assertEquals(1, a.layers.size());
  a.swap(() -> LedgerPage.filterSheet(a)); assertEquals(1, a.layers.size());
 }
}
