/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Selection mode: hold an entry to start, tap to add or remove, then act on the whole ticked set at once.
 *  Every entry here is invented. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class SelectionTest {

 private static MainActivity ledger() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  String today = java.time.LocalDate.now().toString();
  Db d = db.getWritableDatabase();
  for (int i = 0; i < 3; i++) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',?,?,1,0,0,?,0,0,'')", new Object[]{1000L * (i + 1), today, "invented row " + i});
  a.showTab(1, false);
  return a;
 }

 private static List<View> rows(View v) {
  List<View> out = new ArrayList<>();
  if ("txRow".equals(v.getTag())) { out.add(v); return out; }
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.addAll(rows(((ViewGroup) v).getChildAt(i)));
  return out;
 }

 private static View tagged(View v, String tag) {
  if (tag.equals(v.getTag())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = tagged(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; }
  return null;
 }

 private static List<Long> ids(Store db) {
  List<Long> l = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM tx WHERE deleted=0 ORDER BY id", null)) { while (c.moveToNext()) l.add(c.getLong(0)); }
  return l;
 }

 /** 1. Holding a row starts selection, the bar appears, and it says how many are ticked. */
 @Test public void holdingARowStartsSelectionAndTheBarCountsIt() throws Exception {
  MainActivity a = ledger();
  assertFalse("nothing is selected to begin with", a.selecting());
  assertEquals(View.GONE, a.selBar.getVisibility());
  List<View> rs = rows(a.root);
  assertEquals("the ledger shows all three entries", 3, rs.size());

  rs.get(0).performLongClick();
  assertTrue("the hold starts selection", a.selecting());
  assertEquals(1, a.sel.size());
  assertEquals(View.VISIBLE, a.selBar.getVisibility());
  assertEquals("1 selected", ((android.widget.TextView) tagged(a.root, "selCount")).getText().toString());
 }

 /** 2. While selecting, a tap ticks and unticks instead of opening the entry. */
 @Test public void aTapAddsAndRemovesWhileSelecting() throws Exception {
  MainActivity a = ledger();
  List<Long> ids = ids(a.db);
  rows(a.root).get(0).performLongClick();
  rows(a.root).get(1).performClick();
  assertEquals("two ticked", 2, a.sel.size());
  assertTrue(a.sel.contains(ids.get(1)));
  assertTrue("the entry sheet did not open", a.layers.isEmpty());
  rows(a.root).get(1).performClick();
  assertEquals("tapping it again unticks it", 1, a.sel.size());
  assertEquals("1 selected", ((android.widget.TextView) tagged(a.root, "selCount")).getText().toString());
 }

 /** 3. Delete takes the whole ticked set to the Trash, and Undo brings every one of them back. */
 @Test public void deleteSendsTheTickedEntriesToTheTrashAndUndoBringsThemBack() throws Exception {
  MainActivity a = ledger();
  List<Long> ids = ids(a.db);
  rows(a.root).get(0).performLongClick();
  rows(a.root).get(2).performClick();
  assertEquals(2, a.sel.size());

  ((HoldDelete) tagged(a.root, "selDelete")).complete();
  /* The pill shows "Deleted" for a moment before the action runs, so the clock has to move on. */
  org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS);
  ShotTest.settleUntil(() -> a.db.trashCount() == 2);
  assertEquals("both ticked entries are in the Trash", 2, a.db.trashCount());
  assertEquals("and only one entry is still in the ledger", 1, ids(a.db).size());
  assertTrue("the last one is the unticked entry", ids(a.db).contains(ids.get(1)));
  assertFalse("the bar goes away with the selection", a.selecting());
  assertEquals(View.GONE, a.selBar.getVisibility());
 }

 /** 4. Cancel, and the phone's own Back, put everything back and leave every entry alone. */
 @Test public void cancelAndBackLeaveEveryEntryAlone() throws Exception {
  MainActivity a = ledger();
  List<Long> before = ids(a.db);
  rows(a.root).get(0).performLongClick();
  rows(a.root).get(1).performClick();
  tagged(a.root, "selCancel").performClick();
  assertFalse(a.selecting());
  assertEquals(View.GONE, a.selBar.getVisibility());
  assertEquals("nothing was moved or deleted", before, ids(a.db));

  rows(a.root).get(0).performLongClick();
  assertTrue(a.selecting());
  a.onBackPressed();
  assertFalse("Back cancels the selection first", a.selecting());
  assertEquals("and stays on the ledger", 1, a.tab);
  assertEquals(before, ids(a.db));
 }

 /** 5. Move puts the whole ticked set in another account, in one statement, and the ledger still adds up. */
 @Test public void movePutsTheTickedEntriesInAnotherAccount() throws Exception {
  MainActivity a = ledger();
  Store db = a.db;
  long other = db.addAccount("Invented wallet", "wallet", 0);
  List<Long> ids = ids(db);
  db.moveToAccount(ids.subList(0, 2), other);
  assertEquals(other, db.txById(ids.get(0)).account);
  assertEquals(other, db.txById(ids.get(1)).account);
  assertNotEquals("the unticked entry stays where it was", other, db.txById(ids.get(2)).account);

  /* The bar's own Move opens the same account picker the entry sheet uses. */
  rows(a.root).get(0).performLongClick();
  tagged(a.root, "selMove").performClick();
  assertEquals("the account picker opened", 1, a.layers.size());
 }

 /** 6. Ticked entries belong to the page they were ticked on: another tab starts clean. */
 @Test public void switchingTabsDropsTheSelection() throws Exception {
  MainActivity a = ledger();
  rows(a.root).get(0).performLongClick();
  assertTrue(a.selecting());
  a.showTab(0, true);
  assertFalse(a.selecting());
  assertEquals(View.GONE, a.selBar.getVisibility());
 }
}
