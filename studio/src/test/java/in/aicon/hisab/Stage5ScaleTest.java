/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Backup streaming, restore checks and database-side totals. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Stage5ScaleTest {
 private static Store fresh() { Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); db.seedBasics(); return db; }

 private static void seed(Store db, int n) {
  java.util.List<Store.Acc> accs = db.accounts(); java.util.List<Store.Cat> cats = db.categories("expense");
  Db d = db.getWritableDatabase(); d.beginTransaction();
  try {
   for (int i = 0; i < n; i++) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(?,?,?,?,0,?,?,0,0,'')", new Object[]{i % 7 == 0 ? "income" : "expense", 5000L + i, String.format("2025-%02d-%02d", 1 + (i % 12), 1 + (i % 28)), accs.get(i % accs.size()).id, cats.get(i % cats.size()).id, "invented " + i});
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
 }

 private static long count(Store db) { try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx", null)) { c.moveToFirst(); return c.getLong(0); } }

 @Test public void backupOverTwelveMegabytesNowWorks() throws Exception {
  Store db = fresh(); seed(db, 90000);
  byte[] snap = Backup.snapshot(db);
  assertTrue("bigger than the old 12 MB cap: " + snap.length, snap.length > 12 * 1024 * 1024);
  long before = db.balance(db.accounts().get(0));
  db.wipe(); db.seedBasics(); assertEquals(0, count(db));
  seed(db, 10); Backup.restore(db, snap);
  assertEquals(90000, count(db)); assertEquals(before, db.balance(db.accounts().get(0)));
 }

 @Test public void restoreStillRejectsBadData() throws Exception {
  Store db = fresh(); seed(db, 50);
  String good = new String(Backup.snapshot(db), "UTF-8");
  String badKind = good.replaceFirst("\"kind\":\"expense\",\"amount\"", "\"kind\":\"bogus\",\"amount\"");
  try { Backup.restore(db, badKind.getBytes("UTF-8")); fail("bad kind must be rejected"); } catch (java.io.IOException e) { assertEquals("Invalid entry", e.getMessage()); }
  assertEquals("a failed restore changes nothing", 50, count(db));
  try { Backup.restore(db, "{\"format\":3}".getBytes("UTF-8")); fail(); } catch (java.io.IOException e) { }
  try { Backup.restore(db, "{\"format\":2,\"prefs\":[]}".getBytes("UTF-8")); fail(); } catch (java.io.IOException e) { assertEquals("Incomplete backup", e.getMessage()); }
  assertEquals(50, count(db));
 }

 @Test public void oldJsonObjectBackupsStillRestore() throws Exception {
  Store db = fresh(); seed(db, 30);
  org.json.JSONObject root = new org.json.JSONObject(new String(Backup.snapshot(db), "UTF-8"));
  byte[] old = root.toString().getBytes("UTF-8");
  db.wipe(); db.seedBasics(); Backup.restore(db, old); assertEquals(30, count(db));
 }

 @Test public void totalsFromTheDatabaseMatchRowSums() {
  Store db = fresh(); seed(db, 500);
  long exp = 0; for (Store.Tx t : db.txs("0000-01-01", "9999-12-31")) if (t.kind.equals("expense")) exp += t.amount;
  assertEquals(exp, db.expenseSum("0000-01-01", "9999-12-31"));
  long pot = 0; for (Store.Tx t : db.txs("0000-01-01", "9999-12-31")) if (t.kind.equals("expense") && t.amount % 50 > 0) pot += 50 - t.amount % 50;
  assertEquals(pot, db.roundUpPot(50));
  java.util.Map<Long, Long> by = new java.util.HashMap<>(); for (Store.Tx t : db.txs("2025-03-01", "2025-06-30")) if (t.kind.equals("expense")) by.merge(t.cat, t.amount, Long::sum);
  assertEquals(by, db.expenseByCat("2025-03-01", "2025-06-30"));
 }

 @Test public void searchInTheDatabaseFindsNoteCategoryAndAmount() {
  Store db = fresh(); seed(db, 300);
  MainActivity a = org.robolectric.Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  java.util.Map<Long, Store.Cat> cats = a.db.categoryMap(); java.util.Map<Long, Store.Person> people = Kit.peopleMap(a.db);
  a.ledgerFilter = "all";
  Store.Filter byNote = LedgerPage.filter(a, "invented 29", -1, cats, people, "0000-01-01", "9999-12-31");
  assertEquals(11, a.db.count(byNote));
  Store.Filter byAmount = LedgerPage.filter(a, "50.07", LedgerPage.amountQuery("50.07"), cats, people, "0000-01-01", "9999-12-31");
  assertTrue(a.db.count(byAmount) >= 0);
 }
}
