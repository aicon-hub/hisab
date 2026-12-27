/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.nio.file.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Timing and memory at 100,000 and 200,000 invented rows. Writes /tmp/timing-scale-N.txt. JVM numbers, not a phone. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class ScaleTest {
 static void note(int n, String s) throws Exception { Files.write(Paths.get("/tmp/timing-scale-" + n + ".txt"), (s + "\n").getBytes("UTF-8"), StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
 static long usedMb() { Runtime r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()) / (1024 * 1024); }

 interface Step { void run() throws Exception; }
 /** Times a step and returns its milliseconds. A step that throws fails the test: writing "FAILED" into a text file
  *  left the suite green when the screen under test was broken. */
 static long time(int n, String name, Step s) throws Exception {
  System.gc(); long t0 = System.nanoTime();
  s.run();
  long ms = (System.nanoTime() - t0) / 1_000_000;
  note(n, name + ": " + ms + " ms, heap " + usedMb() + " MB");
  return ms;
 }

 static long rows(Store db) { try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx", null)) { return c.moveToFirst() ? c.getLong(0) : -1; } }

 static void seed(Store db, int n) {
  java.util.List<Store.Acc> accs = db.accounts(); java.util.List<Store.Cat> cats = db.categories("expense");
  Db d = db.getWritableDatabase(); d.beginTransaction();
  try {
   for (int i = 0; i < n; i++) {
    int year = 2017 + (i % 10), month = 1 + ((i / 10) % 12); if (year == 2026 && month > 11) month = 11;
    d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(?,?,?,?,0,?,?,0,0,'')", new Object[]{i % 9 == 0 ? "income" : "expense", 10000L + (i % 5000) * 10, String.format("%d-%02d-%02d", year, month, 1 + (i % 28)), accs.get(i % accs.size()).id, cats.get(i % cats.size()).id, "invented row " + (i % 300)});
   }
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
 }

 void run(int n) throws Exception {
  Files.deleteIfExists(Paths.get("/tmp/timing-scale-" + n + ".txt"));
  MainActivity a = Robolectric.buildActivity(MainActivity.class, new android.content.Intent().putExtra("noLaunch", true)).setup().get();
  a.db.wipe(); a.db.seedBasics();
  time(n, "seed " + n + " rows", () -> seed(a.db, n));
  assertEquals("every row was written", n, rows(a.db));
  long home = time(n, "Home", () -> a.showTab(0, false));
  assertTrue("Home took " + home + " ms on " + n + " rows", home < 15000);
  time(n, "Entries (this month, paged)", () -> a.showTab(1, false));
  time(n, "Entries all time + search", () -> { a.ledgerFrom = "2000-01-01"; a.ledgerQuery = "row 7"; a.ledgerKey = ""; a.showTab(1, false); });
  a.ledgerFrom = ""; a.ledgerQuery = ""; a.ledgerKey = "";
  time(n, "Insights", () -> a.showTab(3, false));
  time(n, "Insights all time pie", () -> { a.db.setPref("pieScope", "all"); a.showTab(3, false); });
  time(n, "People", () -> a.showTab(4, false));
  time(n, "Year report", () -> YearReport.open(a));
  time(n, "Net worth", () -> NetWorth.open(a));
  time(n, "Accounts page", () -> Pages.accounts(a));
  time(n, "Backup snapshot", () -> { byte[] b = Backup.snapshot(a.db); assertTrue("the snapshot is not empty", b.length > 1000); note(n, "  snapshot bytes " + b.length); });
  time(n, "Backup zip (Drive)", () -> { byte[] b = DriveBackup.buildZip(a.db, false); note(n, "  zip bytes " + b.length); });
  byte[] before = Backup.snapshot(a.db);
  time(n, "Backup restore", () -> Backup.restore(a.db, before));
  assertEquals("a restore of this ledger keeps every row", n, rows(a.db));
  time(n, "Drop and rebuild indexes (migration cost)", () -> { Db d = a.db.getWritableDatabase(); for (String ix : new String[]{"tx_account", "tx_cat", "tx_person", "tx_live_day", "tx_dest"}) d.execSQL("DROP INDEX IF EXISTS " + ix); Store.addIndexes(d); });
  time(n, "Reopen database", () -> { a.db.close(); a.db.getReadableDatabase(); });
 }

 @Test public void hundredThousand() throws Exception { run(100000); }
 @Test public void twoHundredThousand() throws Exception { run(200000); }
}
