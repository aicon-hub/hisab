/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** 1.0.44 safety build: translation keys, PIN pause timer, caught-error log, forecast, rate and goal rules. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Safety1044Test {
 /** Leave nothing behind for the next test class that shares this JVM. */
 @org.junit.After public void cleanUp() { Store db = new Store(RuntimeEnvironment.getApplication()); db.setPref("pinPause", ""); db.wipe(); db.seedBasics(); }
 private static Store fresh() { Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); db.seedBasics(); return db; }
 private static Store.Tx tx(Store db, String kind, long amount, String day, String note) {
  Store.Tx t = new Store.Tx(); t.kind = kind; t.amount = amount; t.day = day; t.note = note; t.account = db.accounts().get(0).id;
  t.cat = kind.equals("expense") ? db.categories("expense").get(0).id : 0; t.id = db.save(t); return t;
 }

 @Test public void translationTableHasNoDuplicateKeys() {
  assertNotNull(L.ML.get("Home"));
  assertTrue("Duplicate translation keys: " + L.DUPLICATES, L.DUPLICATES.isEmpty());
 }

 @Test public void pinPauseCountsElapsedTimeNotTheClock() {
  Store db = fresh(); Lock.startPause(db, 30000, 1_000_000L, 5_000_000L);
  assertEquals(20000, Lock.waitMs(db, 1_010_000L, 5_010_000L));
  assertEquals(0, Lock.waitMs(db, 1_031_000L, 5_031_000L));
 }
 @Test public void movingTheClockForwardStartsTheFullPauseAgain() {
  Store db = fresh(); Lock.startPause(db, 30000, 1_000_000L, 5_000_000L);
  assertEquals(30000, Lock.waitMs(db, 1_000_000L + 3_600_000L, 5_010_000L));
  assertEquals("the restart is saved", 20000, Lock.waitMs(db, 1_000_000L + 3_600_000L + 10_000L, 5_010_000L + 10_000L));
 }
 @Test public void movingTheClockBackAlsoStartsTheFullPauseAgain() {
  Store db = fresh(); Lock.startPause(db, 60000, 9_000_000L, 5_000_000L);
  assertEquals(60000, Lock.waitMs(db, 1_000_000L, 5_020_000L));
 }
 @Test public void aRebootStartsTheFullPauseAgain() {
  Store db = fresh(); Lock.startPause(db, 120000, 1_000_000L, 5_000_000L);
  assertEquals("elapsed timer restarted from near zero", 120000, Lock.waitMs(db, 1_090_000L, 2_000L));
 }
 @Test public void noPauseMeansNoWait() { assertEquals(0, Lock.waitMs(fresh(), 1L, 1L)); }

 @Test public void caughtErrorsAreWrittenToTheLocalLogAndStayShort() throws Exception {
  android.content.Context c = RuntimeEnvironment.getApplication(); CrashLog.notes(c).delete();
  CrashLog.note(c, "Trash.purge", new IllegalStateException("boom"));
  String s = new String(java.nio.file.Files.readAllBytes(CrashLog.notes(c).toPath()), java.nio.charset.StandardCharsets.UTF_8);
  assertTrue(s.contains("Trash.purge: IllegalStateException boom"));
  for (int i = 0; i < 1000; i++) CrashLog.note(c, "x", new RuntimeException("long line " + i));
  assertTrue(CrashLog.notes(c).length() < 17000);
 }

 @Test public void forecastMonthEnd() {
  Store db = fresh(); tx(db, "expense", 10000, "2027-04-05", "a");
  assertEquals("10,000 by day 10 of a 30 day month", 30000, Forecast.monthEnd(db, LocalDate.parse("2027-04-10")));
  assertEquals("last day: what is spent", 10000, Forecast.monthEnd(db, LocalDate.parse("2027-04-30")));
  assertEquals("first day is too early", 0, Forecast.monthEnd(db, LocalDate.parse("2027-04-01")));
  assertEquals("second day is too early", 0, Forecast.monthEnd(db, LocalDate.parse("2027-04-02")));
  assertEquals("nothing spent in that month", 0, Forecast.monthEnd(db, LocalDate.parse("2027-05-20")));
 }
 @Test public void forecastIgnoresIncomeAndNeedsNoBudget() {
  Store db = fresh(); tx(db, "income", 900000, "2027-04-03", "pay");
  assertEquals(0, Forecast.monthEnd(db, LocalDate.parse("2027-04-10")));
  assertTrue(db.budgets().isEmpty());
  tx(db, "expense", 3000, "2027-04-04", "b");
  assertEquals(9000, Forecast.monthEnd(db, LocalDate.parse("2027-04-10")));
 }

 @Test public void aNewRateNeverRewritesOldEntries() {
  Store db = fresh();
  BigDecimal r1 = TravelFx.parseRate("83.5"), r2 = TravelFx.parseRate("84");
  long a1 = TravelFx.convert(1000, r1); Store.Tx first = tx(db, "expense", a1, "2027-01-10", TravelFx.noteText("USD", 1000, r1, null, null));
  long a2 = TravelFx.convert(1000, r2); tx(db, "expense", a2, "2027-01-11", TravelFx.noteText("USD", 1000, r2, null, null));
  assertNotEquals(a1, a2);
  Store.Tx back = null; for (Store.Tx t : db.txs("2027-01-10", "2027-01-10")) back = t;
  assertEquals(a1, back.amount); assertEquals(first.note, back.note); assertTrue(back.note.endsWith("@ 83.5"));
 }
 @Test public void foreignAmountRoundsHalfUpToWholePaise() {
  assertEquals(83500, TravelFx.convert(1000, new BigDecimal("83.5")));
  assertEquals(1, TravelFx.convert(1, new BigDecimal("0.5")));
 }

 @Test public void goalsAndRoundUpNeverChangeLedgerTotals() {
  Store db = fresh(); tx(db, "expense", 12345, "2027-02-03", "x"); tx(db, "income", 50000, "2027-02-04", "y");
  long bal = db.balance(db.accounts().get(0)), out = db.expenseSum("2027-02-01", "2027-02-28"), in = db.sumKind("income", "2027-02-01", "2027-02-28");
  Store.Goal g = new Store.Goal(); g.name = "Trip"; g.target = 100000; g.saved = 25000; db.saveGoal(g);
  db.setPref("roundUp", "10"); long pot = RoundUp.pot(db);
  assertTrue("round-up gathers something: " + pot, pot > 0);
  g.saved = 99000; db.saveGoal(g);
  assertEquals(bal, db.balance(db.accounts().get(0))); assertEquals(out, db.expenseSum("2027-02-01", "2027-02-28")); assertEquals(in, db.sumKind("income", "2027-02-01", "2027-02-28"));
  assertEquals("no entry was created", 2, db.txs("2027-01-01", "2027-12-31").size());
 }
 
 private static java.util.Set<String> indexes(Store db) {
  java.util.Set<String> s = new java.util.HashSet<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT name FROM sqlite_master WHERE type='index'", null)) { while (c.moveToNext()) s.add(c.getString(0)); }
  return s;
 }
 private static long version(Store db) { try (android.database.Cursor c = db.getReadableDatabase().rawQuery("PRAGMA user_version", null)) { c.moveToFirst(); return c.getLong(0); } }

 @Test public void aVersionFiveDatabaseUpgradesToTheCurrentSchemaWithItsRowsAndNewIndexes() {
  Store old = fresh(); tx(old, "expense", 4200, "2027-03-03", "keep me"); tx(old, "income", 9900, "2027-03-04", "and me");
  Db d = old.getWritableDatabase();
  // Build the tx table exactly as 1.0.66 had it: no fx columns at all. A rollback of user_version on
  // today's schema cannot prove the upgrade path, because the columns are already there.
  d.execSQL("CREATE TABLE tx_v5(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, amount INTEGER NOT NULL, day TEXT NOT NULL, account INTEGER NOT NULL, dest INTEGER NOT NULL DEFAULT 0, cat INTEGER NOT NULL DEFAULT 0, note TEXT NOT NULL DEFAULT '', person INTEGER NOT NULL DEFAULT 0, deleted INTEGER NOT NULL DEFAULT 0, tags TEXT NOT NULL DEFAULT '')");
  d.execSQL("INSERT INTO tx_v5(id,kind,amount,day,account,dest,cat,note,person,deleted,tags) SELECT id,kind,amount,day,account,dest,cat,note,person,deleted,tags FROM tx");
  d.execSQL("DROP TABLE tx"); d.execSQL("ALTER TABLE tx_v5 RENAME TO tx");
  d.execSQL("DROP TABLE IF EXISTS fxrate");
  for (String i : new String[]{"tx_account", "tx_cat", "tx_person", "tx_dest", "tx_live_day", "attach_tx", "tx_day"}) d.execSQL("DROP INDEX IF EXISTS " + i);
  assertFalse(hasCol(d, "fx_code"));
  d.execSQL("PRAGMA user_version = 5"); old.close();
  Store up = new Store(RuntimeEnvironment.getApplication());
  StoreStart.warm(up);
  assertEquals(7, version(up));
  assertTrue("the group column arrives with schema 7", hasCol(up.getWritableDatabase(), "grp"));
  assertTrue(hasCol(up.getReadableDatabase(), "fx_code")); assertTrue(hasCol(up.getReadableDatabase(), "fx_src"));
  assertTrue(indexes(up).containsAll(java.util.Arrays.asList("tx_day", "tx_account", "tx_cat", "tx_person", "tx_dest", "tx_live_day", "attach_tx")));
  assertEquals(2, up.txs("2027-03-01", "2027-03-31").size());
  assertEquals(4200, up.expenseSum("2027-03-01", "2027-03-31"));
  // A second open over an already-migrated file must be harmless, not a duplicate-column crash.
  up.close(); Store again = new Store(RuntimeEnvironment.getApplication()); StoreStart.warm(again);
  assertEquals(7, version(again)); assertEquals(2, again.txs("2027-03-01", "2027-03-31").size());
 }
 static boolean hasCol(Db d, String col) { try (android.database.Cursor c = d.rawQuery("PRAGMA table_info(tx)", null)) { int i = c.getColumnIndex("name"); while (c.moveToNext()) if (col.equals(c.getString(i))) return true; } return false; }
 @Test public void warmOpensTheLedgerAndSeedsBasics() {
  Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); StoreStart.warm(db);
  assertFalse(db.accounts().isEmpty()); assertFalse(db.categories("expense").isEmpty());
 }
}
