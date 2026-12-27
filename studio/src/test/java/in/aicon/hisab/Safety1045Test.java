/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Safety1045Test {
 @After public void cleanUp() { Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); db.seedBasics(); }
 private static Store fresh() { Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); db.seedBasics(); return db; }

 @Test public void aFailedBatchLeavesNothingBehind() {
  Store db = fresh(); long acc = db.accounts().get(0).id; int before = db.recent(1000).size();
  try {
   db.batch(() -> { Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = 100; t.day = "2026-01-01"; t.account = acc; db.save(t); throw new IllegalStateException("stop"); });
   fail("should throw");
  } catch (IllegalStateException expected) { }
  assertEquals(before, db.recent(1000).size());
 }
 @Test public void aBatchKeepsEverythingWhenItEnds() {
  Store db = fresh(); long acc = db.accounts().get(0).id; int before = db.recent(1000).size();
  db.batch(() -> { for (int i = 1; i <= 5; i++) { Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = 100 * i; t.day = "2026-01-0" + i; t.account = acc; db.save(t); } });
  assertEquals(before + 5, db.recent(1000).size());
 }
 @Test public void csvImportIsOneTransactionAndTwiceAddsNothing() {
  Store db = fresh(); String csv = "Date,Type,Amount,Account,To account,Category,Person,Note\n2026-01-01,expense,10.50,Cash,,Food,,Tea\n2026-01-02,expense,20,Cash,,Food,,Lunch\nbad,expense,5,Cash,,,,x\n";
  int[] r = CsvIo.importEntries(db, csv); assertEquals(2, r[0]); assertEquals(1, r[1]);
  assertEquals(0, CsvIo.importEntries(db, csv)[0]);
 }
 private static void waitFor(java.util.concurrent.atomic.AtomicBoolean flag) throws Exception {
  for (int k = 0; k < 200 && !flag.get(); k++) { org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(25); }
  org.robolectric.shadows.ShadowLooper.idleMainLooper();
 }
 @Test public void importJobsRunOffTheMainThreadAndKeepASafetyCopy() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics();
  java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean(); String[] where = new String[1];
  Undo.runOff(a, "import", "Importing entries", h -> { where[0] = Thread.currentThread().getName(); done.set(true); return "Imported 0"; });
  waitFor(done); assertEquals("hisab-job", where[0]); assertNotEquals(Thread.currentThread().getName(), where[0]);
  for (int k = 0; k < 40 && !Undo.available(a, System.currentTimeMillis()); k++) Thread.sleep(25);
  assertTrue("a safety copy exists", Undo.available(a, System.currentTimeMillis()));
 }
 @Test public void aJobThatFailsHalfwayChangesNothing() throws Exception {
  MainActivity a = ShotTest.start(false); a.db.wipe(); a.db.seedBasics(); long acc = a.db.accounts().get(0).id; int before = a.db.recent(1000).size();
  java.util.concurrent.atomic.AtomicBoolean done = new java.util.concurrent.atomic.AtomicBoolean();
  Undo.runOff(a, "import", "Importing entries", h -> { Store.Tx t = new Store.Tx(); t.kind = "expense"; t.amount = 100; t.day = "2026-01-01"; t.account = acc; a.db.save(t); done.set(true); throw new java.io.IOException("halfway"); });
  waitFor(done); Thread.sleep(300); org.robolectric.shadows.ShadowLooper.idleMainLooper();
  assertEquals(before, a.db.recent(1000).size());
 }
}
