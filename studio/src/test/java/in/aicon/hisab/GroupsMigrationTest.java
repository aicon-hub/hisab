/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Groups arrive in schema 7 and backup format 3. These four checks are the whole promise of that change: an old
 *  phone's ledger upgrades in place, an old backup still restores, a new backup carries groups, and nothing that
 *  removes a group ever takes an entry with it. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class GroupsMigrationTest {

 /** The tx table exactly as version 6 created it: same columns, no grp. */
 static final String V6_TX = "CREATE TABLE tx(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, amount INTEGER NOT NULL, day TEXT NOT NULL, account INTEGER NOT NULL, dest INTEGER NOT NULL DEFAULT 0, cat INTEGER NOT NULL DEFAULT 0, note TEXT NOT NULL DEFAULT '', person INTEGER NOT NULL DEFAULT 0, deleted INTEGER NOT NULL DEFAULT 0, tags TEXT NOT NULL DEFAULT '', fx_code TEXT NOT NULL DEFAULT '', fx_rate TEXT NOT NULL DEFAULT '', fx_day TEXT NOT NULL DEFAULT '', fx_src TEXT NOT NULL DEFAULT '')";

 private static Store fresh() { Store db = new Store(RuntimeEnvironment.getApplication()); db.wipe(); db.seedBasics(); return db; }

 private static long count(Store db) { try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx", null)) { c.moveToFirst(); return c.getLong(0); } }

 private static boolean hasColumn(Store db, String col) {
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("PRAGMA table_info(tx)", null)) {
   while (c.moveToNext()) if (col.equals(c.getString(c.getColumnIndex("name")))) return true;
  }
  return false;
 }

 private static void entry(Store db, long id, String kind, long amount, String day, String note) {
  db.getWritableDatabase().execSQL("INSERT INTO tx(id,kind,amount,day,account,dest,cat,note,person,deleted,tags) VALUES(?,?,?,?,1,0,0,?,0,0,'')", new Object[]{id, kind, amount, day, note});
 }

 /** 1. A phone already holding a version-6 ledger upgrades in place: every entry stays, the column and the table
  *  appear, and every entry starts in no group. Nothing is rewritten and nothing is lost. */
 @Test public void upgradeFromVersionSixKeepsEveryEntry() {
  Store db = fresh();
  Db d = db.getWritableDatabase();
  entry(db, 41, "expense", 25000, "2026-05-04", "invented row");
  entry(db, 42, "income", 90000, "2026-06-11", "invented salary");

  /* Turn the file into the version-6 shape: no grp table, no grp column, no grp index. */
  d.execSQL("DROP TABLE grp");
  d.execSQL("DROP INDEX IF EXISTS tx_grp");
  d.execSQL("ALTER TABLE tx RENAME TO tx_v7");
  d.execSQL(V6_TX);
  d.execSQL("INSERT INTO tx(id,kind,amount,day,account,dest,cat,note,person,deleted,tags,fx_code,fx_rate,fx_day,fx_src) SELECT id,kind,amount,day,account,dest,cat,note,person,deleted,tags,fx_code,fx_rate,fx_day,fx_src FROM tx_v7");
  d.execSQL("DROP TABLE tx_v7");
  d.execSQL("PRAGMA user_version=6");
  db.close();

  Store up = new Store(RuntimeEnvironment.getApplication());
  assertEquals("both entries are still there", 2, count(up));
  assertEquals("with their amounts untouched", 25000, up.txById(41).amount);
  assertEquals("and their notes untouched", "invented salary", up.txById(42).note);
  assertEquals("an entry saved before groups existed is in no group", 0, up.txById(41).grp);
  assertTrue("the upgrade adds the column", hasColumn(up, "grp"));
  assertEquals("and starts with no groups", 0, up.groups().size());
  long g = up.addGroup("Trip", "Sky");
  up.setGroup(41, g);
  assertEquals("the upgraded ledger can hold groups", 1, up.groupCount(g));
 }

 /** 2. A backup written before groups existed still restores: it carries no grp table and its entries carry no
  *  grp column, and that is not an error. */
 @Test public void formatTwoBackupRestoresWithNoGroups() throws Exception {
  Store db = fresh();
  entry(db, 7, "expense", 12345, "2026-05-04", "invented row");
  long g = db.addGroup("Trip", "Sky");
  db.setGroup(7, g);
  byte[] two = asFormatTwo(Backup.snapshot(db));
  assertTrue("the test's own file says format 2", new String(two, StandardCharsets.UTF_8).contains("\"format\":2"));

  Store other = fresh();
  Backup.restore(other, two);
  assertEquals("the old backup's entry came back", 1, count(other));
  assertEquals(12345, other.txById(7).amount);
  assertEquals("an old backup has no groups, and that is not an error", 0, other.groups().size());
  assertEquals("its entry is in no group", 0, other.txById(7).grp);
 }

 /** 3. A format-3 backup carries the group itself and which entries are in it. */
 @Test public void formatThreeCarriesGroupsAndMembership() throws Exception {
  Store db = fresh();
  entry(db, 11, "expense", 5000, "2026-01-09", "invented row");
  entry(db, 12, "expense", 7000, "2026-03-19", "invented row");
  long g = db.addGroup("Kerala trip", "Teal");
  db.setGroup(java.util.Arrays.asList(11L, 12L), g);
  byte[] snap = Backup.snapshot(db);
  assertTrue("new backups say format 3", new String(snap, StandardCharsets.UTF_8).contains("\"format\":3"));

  Store other = fresh();
  Backup.restore(other, snap);
  assertEquals("the group came back once", 1, other.groups().size());
  Store.Grp back = other.groups().get(0);
  assertEquals("Kerala trip", back.name);
  assertEquals("with its colour", "Teal", back.colour);
  assertEquals("and both entries in it", 2, other.groupCount(back.id));
  assertEquals("and the money the entries already hold", 12000, other.groupTotals(back.id)[0]);
  assertEquals("the entry knows its group", back.id, other.txById(12).grp);
 }

 /** 4. Removing an entry from view never removes the group's other entries, and Ungroup never deletes an entry:
  *  ungroup and delete are two separate actions, always. */
 @Test public void aDeletedEntryLeavesTheGroupAndUngroupKeepsEveryEntry() throws Exception {
  Store db = fresh();
  entry(db, 21, "expense", 4000, "2026-02-02", "invented row");
  entry(db, 22, "expense", 6000, "2026-02-03", "invented row");
  long g = db.addGroup("Party", "");
  db.setGroup(java.util.Arrays.asList(21L, 22L), g);
  assertEquals(2, db.groupCount(g));

  db.trashTx(21);
  assertEquals("a trashed entry is not counted in the group", 1, db.groupCount(g));
  byte[] snap = Backup.snapshot(db);
  Store other = fresh();
  Backup.restore(other, snap);
  assertEquals("a restored backup keeps the trashed entry in the trash", 2, count(other));
  assertEquals("but the group counts only what is live", 1, other.groupCount(other.groups().get(0).id));

  db.deleteTx(22);
  assertEquals("a permanently deleted entry leaves the group", 0, db.groupCount(g));

  Store again = fresh();
  entry(again, 31, "expense", 1000, "2026-02-04", "invented row");
  entry(again, 32, "expense", 2000, "2026-02-05", "invented row");
  long h = again.addGroup("Moving house", "Sand");
  again.setGroup(java.util.Arrays.asList(31L, 32L), h);
  again.ungroup(h);
  assertNull("the group is gone", again.group(h));
  assertEquals("both entries are still there", 2, count(again));
  assertEquals("and neither is in a group any more", 0, again.txById(31).grp);
  assertEquals(0, again.txById(32).grp);
 }

 /* Rewrites a format-3 snapshot as the format-2 file an older Hisab would have written: format 2, no grp table,
    and no grp member on any entry. The other tables are copied through unchanged. */
 private static byte[] asFormatTwo(byte[] snap) throws Exception {
  ByteArrayOutputStream out = new ByteArrayOutputStream();
  android.util.JsonReader r = new android.util.JsonReader(new InputStreamReader(new ByteArrayInputStream(snap), StandardCharsets.UTF_8));
  android.util.JsonWriter w = new android.util.JsonWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
  r.beginObject(); w.beginObject();
  while (r.hasNext()) {
   String name = r.nextName();
   if (name.equals("grp")) { r.skipValue(); continue; }
   w.name(name);
   if (name.equals("format")) { r.nextInt(); w.value(2); }
   else if (name.equals("tx")) txWithoutGrp(r, w);
   else copy(r, w);
  }
  r.endObject(); w.endObject(); w.close();
  return out.toByteArray();
 }

 private static void txWithoutGrp(android.util.JsonReader r, android.util.JsonWriter w) throws IOException {
  r.beginArray(); w.beginArray();
  while (r.hasNext()) {
   r.beginObject(); w.beginObject();
   while (r.hasNext()) {
    String col = r.nextName();
    if (col.equals("grp")) { r.skipValue(); continue; }
    w.name(col); copy(r, w);
   }
   r.endObject(); w.endObject();
  }
  r.endArray(); w.endArray();
 }

 private static void copy(android.util.JsonReader r, android.util.JsonWriter w) throws IOException {
  switch (r.peek()) {
   case NUMBER: w.value(r.nextLong()); break;
   case STRING: w.value(r.nextString()); break;
   case BOOLEAN: w.value(r.nextBoolean()); break;
   case NULL: r.nextNull(); w.nullValue(); break;
   case BEGIN_ARRAY:
    r.beginArray(); w.beginArray(); while (r.hasNext()) copy(r, w); r.endArray(); w.endArray(); break;
   case BEGIN_OBJECT:
    r.beginObject(); w.beginObject(); while (r.hasNext()) { w.name(r.nextName()); copy(r, w); } r.endObject(); w.endObject(); break;
   default: r.skipValue(); w.nullValue();
  }
 }
}
