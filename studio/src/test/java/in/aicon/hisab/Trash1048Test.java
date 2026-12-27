/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** A Trash with 100,000 entries opens fast, pages, and restores or empties with a few statements. Invented rows only. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class Trash1048Test {
 private static void seedTrashed(Store db, int n, int live) {
  java.util.List<Store.Acc> accs = db.accounts(); java.util.List<Store.Cat> cats = db.categories("expense");
  Db d = db.getWritableDatabase(); d.beginTransaction();
  try {
   for (int i = 0; i < n + live; i++) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',?,?,?,0,?,?,0,?,'')", new Object[]{1000L + i, String.format("2025-%02d-%02d", 1 + (i % 12), 1 + (i % 28)), accs.get(0).id, cats.get(0).id, "test " + i, i < n ? System.currentTimeMillis() - i : 0});
   d.setTransactionSuccessful();
  } finally { d.endTransaction(); }
 }
 private static int count(View v) { int n = 1; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) n += count(((ViewGroup) v).getChildAt(i)); return n; }
 private static View tagged(View v, String tag) { if (tag.equals(v.getTag())) return v; if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = tagged(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; } return null; }

 @Test public void trashOfOneLakhOpensWithOnePageOfRows() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics(); seedTrashed(db, 100000, 5);
  assertEquals(100000, db.trashCount()); assertEquals(Trash.PAGE, db.trashPage(Trash.PAGE, 0).size()); assertEquals(50, db.trashPage(Trash.PAGE, 99950).size());
  long t0 = System.currentTimeMillis(); Trash.open(a); long ms = System.currentTimeMillis() - t0;
  assertTrue("opened in " + ms + " ms", ms < 8000);
  View list = tagged(a.root, "trashList"); assertNotNull(list);
  assertTrue("rows built: " + count(list), count(list) < 3000);
  assertNotNull(tagged(a.root, "trashMore")); assertNotNull(tagged(a.root, "trashRestoreAll")); assertNotNull(tagged(a.root, "trashEmpty"));
 }

 @Test public void showMoreAddsTheNextPageAndPagesDoNotOverlap() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics(); seedTrashed(db, 130, 0);
  java.util.Set<Long> ids = new java.util.HashSet<>(); for (int p = 0; p < 3; p++) for (Store.Tx t : db.trashPage(Trash.PAGE, p * Trash.PAGE)) assertTrue(ids.add(t.id));
  assertEquals(130, ids.size());
  Trash.open(a); View more = tagged(a.root, "trashMore"); assertNotNull(more); more.performClick();
  assertNotNull(tagged(a.root, "trashMore"));
 }

 @Test public void restoreAllAndEmptyUseBulkStatements() throws Exception {
  Store db = ShotTest.start(false).db; db.wipe(); db.seedBasics(); seedTrashed(db, 100000, 5);
  long t0 = System.currentTimeMillis(); assertEquals(100000, db.restoreAllTrash()); assertEquals(0, db.trashCount());
  assertTrue("restore ms " + (System.currentTimeMillis() - t0), System.currentTimeMillis() - t0 < 8000);
  java.util.List<Long> ids = new java.util.ArrayList<>(); try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM tx", null)) { while (c.moveToNext()) ids.add(c.getLong(0)); }
  int[] last = {0}; db.trashMany(ids, n -> last[0] = n); assertEquals(ids.size(), last[0]); assertEquals(ids.size(), db.trashCount());
  assertEquals(ids.size(), db.emptyTrash()); assertEquals(0, db.trashCount());
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx", null)) { c.moveToFirst(); assertEquals(0, c.getLong(0)); }
 }

 @Test public void purgeOnlyTakesEntriesOlderThanThirtyDays() throws Exception {
  Store db = ShotTest.start(false).db; db.wipe(); db.seedBasics(); seedTrashed(db, 10, 0);
  db.getWritableDatabase().execSQL("UPDATE tx SET deleted=? WHERE id IN (SELECT id FROM tx LIMIT 4)", new Object[]{System.currentTimeMillis() - 31L * 24 * 3600 * 1000});
  assertEquals(4, db.purgeTrash().size()); assertEquals(6, db.trashCount());
 }
}
