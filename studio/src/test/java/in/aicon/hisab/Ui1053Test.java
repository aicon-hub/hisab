/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** 1.0.53: category order and menu, more icons, currency list. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Ui1053Test {
 private static List<String> names(Store db, String kind) { List<String> l = new ArrayList<>(); for (Store.Cat c : db.categories(kind)) l.add(c.name); return l; }

 @Test public void aCategoryMovesOnePlaceAndStaysThere() throws Exception {
  Store db = ShotTest.start(false).db; db.wipe();
  long a = db.addCategory("Food", "expense", "food"), b = db.addCategory("Groceries", "expense", "groceries"), c = db.addCategory("Fuel", "expense", "fuel");
  assertEquals(Arrays.asList("Food", "Groceries", "Fuel"), names(db, "expense"));
  assertTrue(db.moveCategory(b, -1));
  assertEquals(Arrays.asList("Groceries", "Food", "Fuel"), names(db, "expense"));
  assertFalse("already first", db.moveCategory(b, -1));
  assertTrue(db.moveCategory(b, 1)); assertTrue(db.moveCategory(b, 1));
  assertEquals(Arrays.asList("Food", "Fuel", "Groceries"), names(db, "expense"));
  assertFalse("already last", db.moveCategory(b, 1));
 }

 @Test public void orderOfSpendingDoesNotTouchIncomeAndNewOnesGoLast() throws Exception {
  Store db = ShotTest.start(false).db; db.wipe();
  long a = db.addCategory("Food", "expense", "food"), b = db.addCategory("Fuel", "expense", "fuel"), s = db.addCategory("Salary", "income", "work"), t = db.addCategory("Gift", "income", "gift");
  db.moveCategory(b, -1); db.moveCategory(t, -1);
  assertEquals(Arrays.asList("Fuel", "Food"), names(db, "expense")); assertEquals(Arrays.asList("Gift", "Salary"), names(db, "income"));
  db.addCategory("Rent", "expense", "rent");
  assertEquals(Arrays.asList("Fuel", "Food", "Rent"), names(db, "expense"));
  db.deleteCategory(a);
  assertEquals(Arrays.asList("Fuel", "Rent"), names(db, "expense"));
 }

 @Test public void aboutAHundredMoreIconsAllDrawAndAreListedOnce() {
  assertTrue(MoreIcons.ALL.length >= 100);
  Set<String> seen = new HashSet<>();
  for (String id : Icons.CATEGORY_ICONS) { assertTrue("twice: " + id, seen.add(id)); assertTrue("no drawing: " + id, Icons.P.containsKey(id)); android.graphics.Path p = Icons.path(id); assertNotNull(id, p); }
  assertTrue(Icons.CATEGORY_ICONS.length >= 135); assertEquals("other", Icons.CATEGORY_ICONS[Icons.CATEGORY_ICONS.length - 1]);
  for (String[] e : MoreIcons.ALL) assertFalse("needs a Malayalam name: " + e[0], e[1].isEmpty());
 }

 @Test public void currencyListHasGulfAndCommonCodesAndAnyOtherCodeStillWorks() {
  Set<String> codes = new HashSet<>(); for (String[] c : Sheets.CODES) codes.add(c[0]);
  for (String c : new String[]{"AED", "SAR", "QAR", "KWD", "OMR", "BHD", "USD", "EUR", "CNY", "CAD", "GBP"}) assertTrue(c, codes.contains(c));
  assertEquals("NOK", TravelFx.parseCode("nok")); assertNull(TravelFx.parseCode("EURO"));
  for (String[] c : Sheets.CODES) assertEquals(c[0], TravelFx.parseCode(c[0]));
 }
}
