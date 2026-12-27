/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class RecheckTest {
 private static void add(Store db, String note, long cat) {
  Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = 1000; t.day = "2026-05-01"; t.account = db.accounts().get(0).id; t.note = note; t.cat = cat; db.save(t);
 }
 @Test public void othersWithFoodWordsMoveToFoodAndTheRestStay() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  add(db, "ചോറ്", 0); add(db, "കഞ്ഞി", 0); add(db, "random thing", 0); add(db, "petrol fill", 0);
  List<long[]> p = Recheck.plan(db);
  assertTrue("both food words found", p.size() >= 2);
  long food = 0; for (Store.Cat c : db.categories("expense")) if (c.name.equalsIgnoreCase("Food")) food = c.id;
  int toFood = 0; for (long[] x : p) if (x[1] == food) toFood++;
  assertEquals(2, toFood);
  db.applyCategories(p); int stillOther = 0; for (Store.Tx t : db.recent(100)) if (t.cat == 0 && "random thing".equals(t.note)) stillOther++;
  assertEquals(1, stillOther); assertTrue(Recheck.plan(db).size() <= p.size() - 2);
 }

 @Test public void joinerSpellingsAndOtherCategoryNamesStillMatch() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  // same words typed with a zero width joiner, and an old chillu spelling
  add(db, "ചോറ്\u200d", 0); add(db, "ക\u0d1e\u0d4d\u0d1e\u0d3fയും", 0); add(db, "ബിരിയാണി\u200c", 0); add(db, "random thing", 0);
  assertEquals("food", CategoryIcons.suggest("ബിരിയാണി\u200c")); assertEquals("food", CategoryIcons.suggest("ദോശ\u200d"));
  assertEquals(3, Recheck.plan(db).size());
 }
 @Test public void categoriesNamedLikeFoodDrinksAndOthersAreFound() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe();
  db.addCategory("Food & drinks", "expense", "food"); db.addCategory("Others", "expense", "other"); db.addAccount("Cash", "cash", 0);
  long others = 0; for (Store.Cat c : db.categories("expense")) if (c.name.equals("Others")) others = c.id;
  add(db, "chaya", others); add(db, "kanji", others); add(db, "bus", others);
  assertEquals(2, Recheck.plan(db).size());
 }
}
