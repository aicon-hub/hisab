/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The home lines added in 1.0.80, and the rule that a stray voice error never lands on a sheet. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Hf1080Test {
 MainActivity a;

 @Before public void start() throws Exception { a = ShotTest.start(false); }

 private static StringBuilder walk(View v, StringBuilder b) {
  if (v instanceof TextView) b.append(((TextView) v).getText()).append('\n');
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) walk(((ViewGroup) v).getChildAt(i), b);
  return b;
 }

 /** Moved with the redesign: the seven-day figure is a pill at the foot of the chart card, not a line in the hero. */
 @Test public void theHomeShowsTheLastSevenDaysAndWhatThatIsADay() throws Exception {
  Store.Tx t = HomePage.parse(a.db, "tea 40"); assertNotNull(t); a.db.save(t);
  a.refresh();
  View pill = a.tabHost.findViewWithTag("weekLine"); assertNotNull("the seven-day pill is on the home", pill);
  String text = ((TextView) pill).getText().toString();
  assertTrue("it carries the spent figure: " + text, text.contains("40"));
  assertTrue("and it says what that is a day: " + text, text.contains("a day"));
 }

 @Test public void aVoiceErrorIsNotShownOverASheet() throws Exception {
  assertFalse("nothing is open on the home", Voice.sheetIsOpen(a));
  BillScan.open(a);
  assertTrue("the bill sheet is a sheet", Voice.sheetIsOpen(a));
  a.closeTop();
  assertFalse("and closing it clears the guard", Voice.sheetIsOpen(a));
 }

 @Test public void theHelperLineIsGoneAsHeAsked() throws Exception {
  long food = -1; for (Store.Cat c : a.db.categoryMap().values()) if (c.name.equals("Food")) food = c.id;
  assertTrue("a Food category exists", food > 0);
  a.db.setBudget(food, 200000);
  Store.Tx t = HomePage.parse(a.db, "tea 40"); assertNotNull(t); a.db.save(t);
  a.refresh();
  String text = walk(a.tabHost, new StringBuilder()).toString();
  /* 30 Dec spec: the verbose helper lines are cut, so the card carries the number and the bar, not a sentence. */
  assertFalse("no per-day helper line", text.contains("a day for the rest of the month"));
  assertFalse("no pace caption", text.contains("Thin mark shows where the month is today"));
 }
}
