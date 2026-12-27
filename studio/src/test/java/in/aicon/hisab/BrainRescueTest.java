/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.time.LocalDate;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class BrainRescueTest {
 MainActivity a; LocalDate today = LocalDate.now();
 @Before public void start() { a = Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get(); a.db.wipe(); a.db.seedBasics(); }
 ChatBrain.Reply rescue(String s) { return Brain.rescue(a, ChatBrain.ask(a.db, s, today), s, today); }
 BrainModel.Result r(String l) { return new BrainModel.Result(l, 0.95); }

 @Test public void everyRewriteIsUnderstoodByTheRules() {
  String[][] cases = {{"help", "", "x"}, {"query_balance", "", "x"}, {"query_spend", "", "x"}, {"add_expense", "tea 30", "tea 30"}, {"add_income", "", "salary 500"}, {"set_setting", "dark", "dark theme please"}, {"set_setting", "motion", "reduce motion"}};
  for (String[] c : cases) {
   String raw = c[2]; String canon = Brain.canonical(r(c[0]), BrainSlots.extract(raw), raw);
   assertNotNull(c[0], canon); ChatBrain.Reply x = ChatBrain.ask(a.db, canon, today);
   assertTrue(c[0] + " -> " + canon, !x.intent.isEmpty() || !x.act.isEmpty() || x.direct || x.text.startsWith("You can ask"));
  }
 }

 @Test public void rewritesKeepSlots() {
  assertEquals("add tea 30", Brain.canonical(r("add_expense"), BrainSlots.extract("tea 30"), "tea 30"));
  assertEquals("add food 200 yesterday", Brain.canonical(r("add_expense"), BrainSlots.extract("food 200 yesterday"), "food 200 yesterday"));
  assertEquals("set dark mode", Brain.canonical(r("set_setting"), BrainSlots.extract("dark theme"), "dark theme"));
  assertNull("no amount, no guess", Brain.canonical(r("add_expense"), BrainSlots.extract("food"), "food"));
 }

 @Test public void rescueTurnsAnAddIntoAConfirmCard() {
  ChatBrain.Reply x = rescue("pls put chaya 30 rs");
  assertEquals("add", x.act); assertNotNull(x.tx); assertEquals(3000, x.tx.amount);
 }

 @Test public void switchOffKeepsTheOldAnswer() {
  a.db.setPref("brainOn", "0"); String s = "pls put chaya 30 rs";
  ChatBrain.Reply first = ChatBrain.ask(a.db, s, today); assertSame(first, Brain.rescue(a, first, s, today));
 }

 @Test public void rulesAnswerStaysFirst() {
  ChatBrain.Reply first = ChatBrain.ask(a.db, "what is left this month", today);
  assertSame(first, Brain.rescue(a, first, "what is left this month", today));
 }
}
