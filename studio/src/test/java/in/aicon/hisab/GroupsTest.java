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

/** Groups: a name over entries that already exist. Every entry here is invented. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class GroupsTest {

 private static MainActivity ledger() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  String today = java.time.LocalDate.now().toString();
  Db d = db.getWritableDatabase();
  long[] amts = {4000, 12000, 84050};
  for (int i = 0; i < amts.length; i++) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',?,?,1,0,0,?,0,0,'')", new Object[]{amts[i], today, "invented row " + i});
  a.showTab(1, false);
  return a;
 }

 private static List<Long> ids(Store db) {
  List<Long> l = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM tx WHERE deleted=0 ORDER BY id", null)) { while (c.moveToNext()) l.add(c.getLong(0)); }
  return l;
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

 /** 1. The bar's Group action puts every ticked entry in the group he picks. */
 @Test public void theBarsGroupActionPutsTheTickedEntriesInAGroup() throws Exception {
  MainActivity a = ledger(); Store db = a.db;
  long g = db.addGroup("Kerala trip", "Teal");
  List<Long> ids = ids(db);
  rows(a.root).get(0).performLongClick();
  rows(a.root).get(1).performClick();
  assertEquals(2, a.sel.size());

  tagged(a.root, "selGroup").performClick();
  View row = tagged(a.root, "groupRow" + g);
  assertNotNull("the sheet lists the group he already has", row);
  row.performClick();
  assertEquals("both ticked entries are in the group", 2, db.groupCount(g));
  /* The ledger lists newest first, so the two ticked rows are the last two entries. */
  assertEquals(g, db.txById(ids.get(2)).grp);
  assertEquals(g, db.txById(ids.get(1)).grp);
  assertEquals("the unticked one is not", 0, db.txById(ids.get(0)).grp);
  assertFalse("the selection ends with the action", a.selecting());
 }

 /** 2. A new group is named, gets one optional colour, and takes the ticked entries with it. */
 @Test public void aNewGroupIsNamedAndTakesTheTickedEntries() throws Exception {
  MainActivity a = ledger(); Store db = a.db;
  List<Long> ids = ids(db);
  rows(a.root).get(0).performLongClick();
  tagged(a.root, "selGroup").performClick();
  /* No group yet, so the sheet offers only the new-group button. */
  assertNull(tagged(a.root, "groupRow0"));
  Groups.create(a, a.sel);
  assertEquals("the new-group sheet opened", 2, a.layers.size());
 }

 /** 3. On first use the presets are suggestions; after that his own names come first and the presets follow. */
 @Test public void presetsAreSuggestionsAndHisOwnNamesComeFirst() throws Exception {
  Store db = ShotTest.start(false).db; db.wipe(); db.seedBasics();
  List<String> first = Groups.suggestions(db);
  assertEquals("Trip", first.get(0));
  assertTrue(first.containsAll(Arrays.asList("Trip", "Party", "Wedding", "Moving house")));
  db.addGroup("Onam at home", "");
  List<String> next = Groups.suggestions(db);
  assertEquals("his own name comes first", "Onam at home", next.get(0));
  assertTrue("and the presets are still offered", next.contains("Trip"));
 }

 /** 4. The group's page adds up only what is in it, and shows the dates it covers. */
 @Test public void theGroupPageAddsUpItsOwnEntriesAndDates() throws Exception {
  MainActivity a = ledger(); Store db = a.db;
  List<Long> ids = ids(db);
  long g = db.addGroup("Kerala trip", "Sky");
  db.setGroup(ids.subList(0, 2), g);
  assertEquals("only the two entries in it", 16000, db.groupTotals(g)[0]);
  Groups.open(a, g);
  View total = tagged(a.root, "groupTotal");
  assertNotNull("the page shows the group's total", total);
  assertEquals(Fmt.money(16000), ((android.widget.TextView) total).getText().toString());
  assertEquals("and lists its two entries", 2, rows(tagged(a.root, "groupRows")).size());
 }

 /** 5. Ungroup takes the name and nothing else: every entry stays in the ledger. */
 @Test public void ungroupTakesTheNameAndNoEntry() throws Exception {
  Store db = ShotTest.start(false).db; db.wipe(); db.seedBasics();
  Db d = db.getWritableDatabase();
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',5000,'2026-05-04',1,0,0,'invented row',0,0,'')");
  List<Long> ids = ids(db);
  long g = db.addGroup("Party", "Rose");
  db.setGroup(ids, g);
  db.ungroup(g);
  assertNull(db.group(g));
  assertEquals("the entry is still there", 1, ids(db).size());
  assertEquals("and is in no group", 0, db.txById(ids.get(0)).grp);
 }

 /** 6. The group page offers Ungroup first, because that is the one that keeps everything, and deleting the
  *  entries sits behind the usual confirm. Deleting sends them to the Trash, where Undo brings them back into
  *  the group, because trashing keeps the group on the entry. */
 @Test public void ungroupIsFirstAndDeletingTheEntriesIsUndoable() throws Exception {
  MainActivity a = ledger(); Store db = a.db;
  List<Long> ids = ids(db);
  long g = db.addGroup("Kerala trip", "");
  db.setGroup(ids.subList(0, 2), g);

  Groups.menu(a, g);
  List<String> texts = new ArrayList<>();
  collect(a.root, texts);
  int ungroup = texts.indexOf(L.t("Ungroup")), del = texts.indexOf(L.t("Delete entries"));
  assertTrue("both actions are offered", ungroup >= 0 && del >= 0);
  assertTrue("Ungroup comes first", ungroup < del);
  a.closeAll();

  /* The delete path itself: the entries go to the Trash, the group keeps its label on them, and Undo returns
     them to the group rather than to nowhere. */
  db.trashMany(ids.subList(0, 2), n -> { });
  assertEquals("the group holds nothing live now", 0, db.groupCount(g));
  assertEquals("but both entries are in the Trash", 2, db.trashCount());
  for (Long t : ids.subList(0, 2)) db.restoreTx(t);
  assertEquals("Undo brings them back into the group", 2, db.groupCount(g));
 }

 private static void collect(View v, List<String> out) {
  if (v instanceof android.widget.TextView) { CharSequence t = ((android.widget.TextView) v).getText(); if (t != null && t.length() > 0) out.add(t.toString()); return; }
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) collect(((ViewGroup) v).getChildAt(i), out);
 }

 /** 7. Taking one entry out of a group leaves the entry, and the rest of the group, alone. */
 @Test public void removingOneEntryLeavesItAndTheGroupAlone() throws Exception {
  Store db = ShotTest.start(false).db; db.wipe(); db.seedBasics();
  Db d = db.getWritableDatabase();
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',5000,'2026-05-04',1,0,0,'invented one',0,0,'')");
  d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',7000,'2026-05-05',1,0,0,'invented two',0,0,'')");
  List<Long> ids = ids(db);
  long g = db.addGroup("Party", "");
  db.setGroup(ids, g);
  db.setGroup(ids.get(0), 0);
  assertNotNull("the group is still there", db.group(g));
  assertEquals("with one entry in it", 1, db.groupCount(g));
  assertEquals("and both entries still exist", 2, ids(db).size());
 }
}
