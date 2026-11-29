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
}
