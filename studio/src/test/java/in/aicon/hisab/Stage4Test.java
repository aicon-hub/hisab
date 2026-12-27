/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.database.Cursor;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Stage 4: indexes and timing on 20,000 invented rows, Drive upload limits, reduce motion. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Stage4Test {
 private static Store fresh() { Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); db.seedBasics(); return db; }

 @Test public void indexesExist() {
  Store db = fresh();
  java.util.Set<String> have = new java.util.HashSet<>();
  try (Cursor c = db.getReadableDatabase().rawQuery("SELECT name FROM sqlite_master WHERE type='index'", null)) { while (c.moveToNext()) have.add(c.getString(0)); }
  for (String n : new String[]{"tx_day", "tx_account", "tx_cat", "tx_person", "tx_dest", "tx_live_day", "attach_tx"}) assertTrue(n, have.contains(n));
  Store.addIndexes(db.getWritableDatabase());
 }

 @Test public void twentyThousandRowsStayFast() throws Exception {
  Store db = fresh(); Db d = db.getWritableDatabase();
  d.beginTransaction();
  try {
   for (int i = 0; i < 20000; i++) {
    String day = String.format("2026-%02d-%02d", 1 + (i % 12), 1 + (i % 28));
    d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(?,?,?,?,0,?,?,0,?,'')", new Object[]{i % 9 == 0 ? "income" : "expense", 10000L + i, day, 1 + (i % 3), 1 + (i % 8), "invented row " + i, i % 50 == 0 ? 1 : 0});
   }
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
  String[] queries = {
   "SELECT COUNT(*), SUM(amount) FROM tx WHERE deleted=0 AND day LIKE '2026-03-%'",
   "SELECT cat, SUM(amount) FROM tx WHERE deleted=0 AND kind='expense' GROUP BY cat",
   "SELECT * FROM tx WHERE deleted=0 AND account=2 ORDER BY day DESC LIMIT 60",
   "SELECT COUNT(*) FROM tx WHERE cat=3 AND deleted=0",
   "SELECT * FROM tx WHERE deleted=1 ORDER BY day DESC"};
  StringBuilder report = new StringBuilder("20,000 invented rows, Robolectric JVM (not a phone)\n");
  for (String q : queries) {
   long t0 = System.nanoTime(); int rows = 0;
   try (Cursor c = d.rawQuery(q, null)) { while (c.moveToNext()) rows++; }
   long ms = (System.nanoTime() - t0) / 1_000_000;
   report.append(ms).append(" ms, ").append(rows).append(" rows: ").append(q).append("\n");
   assertTrue(q + " took " + ms + " ms", ms < 1500);
  }
  long t0 = System.nanoTime(); db.getReadableDatabase(); db.pref("x", "y");
  java.nio.file.Files.write(java.nio.file.Paths.get("/tmp/timing-20000.txt"), report.toString().getBytes("UTF-8"));
  Store.addIndexes(d);
 }

 @Test public void uploadLimitsDecideCorrectly() {
  long now = 1_000_000_000L, min = 60_000L;
  assertEquals(DrivePolicy.GO, DrivePolicy.decide(now, now - 10 * min, 5, 0, 24, false, false));
  assertEquals(DrivePolicy.WAIT, DrivePolicy.decide(now, now - 2 * min, 5, 0, 24, false, false));
  assertEquals(DrivePolicy.CAP, DrivePolicy.decide(now, now - 99 * min, 5, 24, 24, false, true));
  assertEquals(DrivePolicy.NO_WIFI, DrivePolicy.decide(now, now - 99 * min, 5, 0, 24, true, false));
  assertEquals(DrivePolicy.GO, DrivePolicy.decide(now, now - 99 * min, 5, 0, 24, true, true));
  assertEquals(4000, DrivePolicy.waitMs(now, now - 10 * min, 5));
  assertEquals(3 * min, DrivePolicy.waitMs(now, now - 2 * min, 5));
 }

 @Test public void dailyCountResetsEachDay() {
  Store db = fresh(); long day1 = 1_700_000_000_000L, day2 = day1 + 36 * 3600_000L;
  DrivePolicy.recordUpload(db, day1); DrivePolicy.recordUpload(db, day1);
  assertEquals(2, DrivePolicy.countToday(db, day1)); assertEquals(0, DrivePolicy.countToday(db, day2));
  db.setPref("driveGapMin", "0"); assertEquals(1, DrivePolicy.gapMin(db));
  db.setPref("driveDailyCap", "abc"); assertEquals(DrivePolicy.DEFAULT_CAP, DrivePolicy.cap(db));
 }

 @Test public void reduceMotionDefaultsToLowRamUntilChosen() {
  Store db = fresh();
  assertTrue(Ui.reduceFrom(db, true)); assertFalse(Ui.reduceFrom(db, false));
  db.setPref("reduceMotion", "0"); assertFalse(Ui.reduceFrom(db, true));
  db.setPref("reduceMotion", "1"); assertTrue(Ui.reduceFrom(db, false));
 }
}
