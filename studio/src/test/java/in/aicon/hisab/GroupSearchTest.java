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

/** A group is reachable from the Ledger's search and can filter the Ledger. Invented entries only. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class GroupSearchTest {

 private static MainActivity ledger() throws Exception {
  MainActivity a = ShotTest.start(false); Store db = a.db; db.wipe(); db.seedBasics();
  Db d = db.getWritableDatabase();
  String[][] rows = {{"4000","2026-12-18","Tea at the tea shop"},{"12000","2026-12-20","Auto to the station"},{"65000","2026-12-26","Train tickets"}};
  for (String[] x : rows) d.execSQL("INSERT INTO tx(kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES('expense',?,?,1,0,0,?,0,0,'')", new Object[]{Long.parseLong(x[0]), x[1], x[2]});
  a.showTab(1, false);
  return a;
 }

 private static View tagged(View v, String tag) {
  if (tag.equals(v.getTag())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = tagged(((ViewGroup) v).getChildAt(i), tag); if (r != null) return r; }
  return null;
 }

 private static View text(View v, String s) {
  if (v instanceof android.widget.TextView && s.contentEquals(((android.widget.TextView) v).getText())) return v;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { View r = text(((ViewGroup) v).getChildAt(i), s); if (r != null) return r; }
  return null;
 }

 private static int rowCount(View v) {
  if ("txRow".equals(v.getTag())) return 1;
  int n = 0;
  if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) n += rowCount(((ViewGroup) v).getChildAt(i));
  return n;
 }

 /** 1. Searching a group's name finds the group itself, and opening it shows its page. */
 @Test public void searchingAGroupNameFindsTheGroupAndOpensIt() throws Exception {
  MainActivity a = ledger(); Store db = a.db;
  long g = db.addGroup("Kerala trip", "Teal");
  List<Long> ids = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM tx ORDER BY id", null)) { while (c.moveToNext()) ids.add(c.getLong(0)); }
  db.setGroup(ids.subList(1, 3), g);

  a.ledgerQuery = "kerala"; a.refresh();
  View hit = tagged(a.root, "groupHit" + g);
  assertNotNull("the group is in the results", hit);
  hit.performClick();
  assertNotNull("its page opened", tagged(a.root, "groupTotal"));
  assertEquals("with its two entries", 2, rowCount(tagged(a.root, "groupRows")));
 }

 /** 2. The same search also lists the group's entries, so a search never hides them. */
 @Test public void searchingAGroupNameAlsoListsItsEntries() throws Exception {
  MainActivity a = ledger(); Store db = a.db;
  long g = db.addGroup("Kerala trip", "");
  List<Long> ids = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM tx ORDER BY id", null)) { while (c.moveToNext()) ids.add(c.getLong(0)); }
  db.setGroup(ids.subList(1, 3), g);
  a.ledgerQuery = "kerala"; a.refresh();
  assertEquals("both of the group's entries are listed", 2, rowCount(a.tabHost));
 }

 /** 3. The group filter narrows the Ledger to that group, and clearing it brings everything back. */
 @Test public void theGroupFilterNarrowsTheLedgerAndClearingRestoresIt() throws Exception {
  MainActivity a = ledger(); Store db = a.db;
  long g = db.addGroup("Kerala trip", "");
  List<Long> ids = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT id FROM tx ORDER BY id", null)) { while (c.moveToNext()) ids.add(c.getLong(0)); }
  db.setGroup(ids.subList(0, 2), g);
  assertEquals("all three entries to begin with", 3, rowCount(a.tabHost));

  a.ledgerGrp = g; a.refresh();
  assertEquals("only the two in the group", 2, rowCount(a.tabHost));

  a.ledgerGrp = 0; a.refresh();
  assertEquals("clearing the filter brings the third back", 3, rowCount(a.tabHost));
 }

 /** 4. The filter sheet offers the groups he has, and picking one filters the Ledger. */
 @Test public void theFilterSheetOffersTheGroups() throws Exception {
  MainActivity a = ledger(); Store db = a.db;
  long g = db.addGroup("Kerala trip", "");
  LedgerPage.filterSheet(a);
  View btn = tagged(a.root, "filterGroup");
  assertNotNull("the filter sheet has a group row", btn);
  assertEquals("Any group", ((android.widget.TextView) btn).getText().toString());
  btn.performClick();
  View label = text(a.root, "Kerala trip");
  assertNotNull("the group is offered by name", label);
  ((View) label.getParent()).performClick();
  assertEquals("picking it filters the ledger", g, a.ledgerGrp);
 }
}
