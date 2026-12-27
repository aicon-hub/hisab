/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * The gate is the safety property: a wrong figure must be impossible, not unlikely. These tests are the proof.
 * They need no model file, because the gate is what stands between a bad sentence and the user's money.
 */
public class TinySlotsTest {
 private static final String[] CATS = {"Food", "Travel", "Transport", "Groceries", "Shopping", "Bills", "Rent", "Health", "Entertainment", "Education", "Fuel", "Other"};
 private static final String[] ONE = {"₹1,240"};

 @Test public void fillsThePlaceholderWithHisabsOwnFigure() {
  assertEquals("You spent ₹1,240 this month.", TinySlots.fill(TinySlots.SPEND, "You spent [AMT] this month.", ONE, null, CATS));
 }

 @Test public void refusesASentenceThatCarriesItsOwnDigit() {
  assertNull(TinySlots.fill(TinySlots.SPEND, "You spent 8,336 this month.", ONE, null, CATS));
  assertNull(TinySlots.fill(TinySlots.SPEND, "You spent [AMT] 12 times this month.", ONE, null, CATS));
 }

 @Test public void refusesTheWrongKindOfSentence() {
  /* The failure the spike measured: a budget sentence answering a balance question. Right figures, wrong sentence. */
  assertNull(TinySlots.fill(TinySlots.BALANCE, "You have spent [AMT] of your [AMT2] Food budget.", new String[]{"₹900", "₹2,000"}, "Food", CATS));
  assertNull(TinySlots.fill(TinySlots.SPEND, "You have [AMT] left this month.", ONE, null, CATS));
  assertNull(TinySlots.fill(TinySlots.BALANCE, "You spent [AMT] this month.", ONE, null, CATS));
  assertNull(TinySlots.fill(TinySlots.INCOME, "You spent [AMT] this month.", ONE, null, CATS));
  assertNull(TinySlots.fill(TinySlots.LEFT, "You have spent [AMT] of your budget.", ONE, null, CATS));
 }

 @Test public void refusesTheWrongNumberOfPlaceholders() {
  assertNull(TinySlots.fill(TinySlots.SPEND, "You spent [AMT] this month and [AMT2] last month.", ONE, null, CATS));
  assertNull(TinySlots.fill(TinySlots.COMPARE, "You spent [AMT] this month.", new String[]{"₹1", "₹2"}, null, CATS));
 }

 @Test public void refusesACategorySentenceForTheWrongCategory() {
  assertNull(TinySlots.fill(TinySlots.SPEND_CAT, "You spent [AMT] on Travel this month.", ONE, "Food", CATS));
  assertNull(TinySlots.fill(TinySlots.BUDGET, "You have spent [AMT] of your [AMT2] Travel budget.", new String[]{"₹1", "₹2"}, "Food", CATS));
  assertNull(TinySlots.fill(TinySlots.TOP, "Your biggest spending was on Travel at [AMT].", ONE, "Food", CATS));
  assertEquals("You spent ₹1,240 on Food this month.", TinySlots.fill(TinySlots.SPEND_CAT, "You spent [AMT] on Food this month.", ONE, "Food", CATS));
 }

 @Test public void aPlainSpendingSentenceCannotNameACategory() {
  /* "You spent [AMT] on Food" answering a total-spend question would put the total under Food. */
  assertNull(TinySlots.fill(TinySlots.SPEND, "You spent [AMT] on Food this month.", ONE, null, CATS));
 }

 @Test public void fillsBothFiguresOfATwoFigureAnswer() {
  assertEquals("You spent ₹1,240 this month and ₹980 last month.",
   TinySlots.fill(TinySlots.COMPARE, "You spent [AMT] this month and [AMT2] last month.", new String[]{"₹1,240", "₹980"}, null, CATS));
  assertEquals("You have spent ₹900 of your ₹2,000 Food budget.",
   TinySlots.fill(TinySlots.BUDGET, "You have spent [AMT] of your [AMT2] Food budget.", new String[]{"₹900", "₹2,000"}, "Food", CATS));
 }

 @Test public void refusesMoreThanOneSentenceOrAnUnfinishedOne() {
  assertNull(TinySlots.fill(TinySlots.SPEND, "You spent [AMT] this month. Ask again.", ONE, null, CATS));
  assertNull(TinySlots.fill(TinySlots.SPEND, "You spent [AMT] this month", ONE, null, CATS));
  assertNull(TinySlots.fill(TinySlots.SPEND, "", ONE, null, CATS));
  assertNull(TinySlots.fill(TinySlots.SPEND, null, ONE, null, CATS));
 }

 @Test public void refusesWhenTheFiguresAreMissing() {
  assertNull(TinySlots.fill(TinySlots.SPEND, "You spent [AMT] this month.", null, null, CATS));
  assertNull(TinySlots.fill(TinySlots.SPEND, "You spent [AMT] this month.", new String[0], null, CATS));
  assertNull(TinySlots.fill(TinySlots.COMPARE, "You spent [AMT] this month and [AMT2] last month.", new String[]{"₹1"}, null, CATS));
 }

 @Test public void neverLetsAPlaceholderSurvive() {
  String out = TinySlots.fill(TinySlots.SPEND, "You spent [AMT] this month.", ONE, null, CATS);
  assertTrue(out != null && out.indexOf('[') < 0 && out.indexOf(']') < 0);
 }

 @Test public void malayalamIsBlockedBeforeTheModel() {
  assertTrue(TinyAsk.ml("ഈ മാസം എത്ര ചെലവായി"));
  assertTrue(TinyAsk.ml("balance എത്ര"));
  assertTrue(!TinyAsk.ml("what is my balance"));
 }

 @Test public void questionTypesMapToTheShapesTheModelWasTrainedOn() {
  assertEquals(TinySlots.BALANCE, TinyAsk.type("account balances", false));
  assertEquals(TinySlots.SPEND, TinyAsk.type("spending, this month", false));
  assertEquals(TinySlots.SPEND_CAT, TinyAsk.type("spending on Food, this month", true));
  assertEquals(TinySlots.COMPARE, TinyAsk.type("compare with last month", false));
  assertEquals(TinySlots.LEFT, TinyAsk.type("money left", false));
  assertEquals(TinySlots.BUDGET, TinyAsk.type("budgets", false));
  assertEquals(TinySlots.INCOME, TinyAsk.type("income", false));
  assertEquals(TinySlots.TOP, TinyAsk.type("top categories or biggest expenses", false));
  assertEquals(TinySlots.AVERAGE, TinyAsk.type("daily average", false));
  assertEquals(-1, TinyAsk.type("who owes whom", false));
  assertEquals(-1, TinyAsk.type("add an entry", false));
 }

 @Test public void anIntentWithNoFiguresIsNeverAnsweredByTheModel() {
  assertEquals(-1, TinyAsk.type("recent entries", false));
  assertEquals(-1, TinyAsk.type("delete the last entry", false));
 }
}
