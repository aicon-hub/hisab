/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import java.time.*;
import java.util.*;

/** On-device ledger. One SQLite file, no network, no server. Amounts are minor units (paise). */
public final class Store extends Sql {
 static final class Acc { long id; String name, kind; long opening; }
 static final class Cat { long id; String name, kind, icon; }
 static final class Person { long id; String name, phone; }
 static final class Tx { long id; String kind, day, note; long amount, account, dest, cat, person; long deleted; String tags = "";
  /** The foreign rate this entry was converted with, when it has one: the code, the rate, the day
   *  that rate belongs to, and where it came from (frankfurter, fawazahmed0, or manual). Stored on
   *  the row so an old entry never moves when rates change. */
  String fxCode = "", fxRate = "", fxDay = "", fxSrc = "";
  /** The group this entry belongs to, or 0. A group is only a name over entries that already exist. */
  long grp; }
 static final class Goal { long id; String name, icon; long target, saved; }
 static final class Rec { long id; String title, kind, period, next; long amount, account, cat; boolean active; }
 static final class Att { long id; long tx; String path; }

 static final String[] KINDS = {"expense", "income", "transfer", "lent", "borrowed"};
 final Context ctx;

 Store(Context c) { super(c.getApplicationContext(), Profiles.dbName(c), 7); ctx = c.getApplicationContext(); }

 @Override void onCreate(Db d) {
  d.execSQL("CREATE TABLE prefs(k TEXT PRIMARY KEY, v TEXT NOT NULL)");
  d.execSQL("CREATE TABLE account(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, kind TEXT NOT NULL, opening INTEGER NOT NULL DEFAULT 0)");
  d.execSQL("CREATE TABLE category(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, kind TEXT NOT NULL, icon TEXT NOT NULL)");
  d.execSQL("CREATE TABLE person(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, phone TEXT NOT NULL DEFAULT '')");
  d.execSQL("CREATE TABLE tx(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, amount INTEGER NOT NULL, day TEXT NOT NULL, account INTEGER NOT NULL, dest INTEGER NOT NULL DEFAULT 0, cat INTEGER NOT NULL DEFAULT 0, note TEXT NOT NULL DEFAULT '', person INTEGER NOT NULL DEFAULT 0, deleted INTEGER NOT NULL DEFAULT 0, tags TEXT NOT NULL DEFAULT '', fx_code TEXT NOT NULL DEFAULT '', fx_rate TEXT NOT NULL DEFAULT '', fx_day TEXT NOT NULL DEFAULT '', fx_src TEXT NOT NULL DEFAULT '', grp INTEGER NOT NULL DEFAULT 0)");
  d.execSQL("CREATE INDEX tx_day ON tx(day)");
  d.execSQL("CREATE TABLE budget(cat INTEGER PRIMARY KEY, amount INTEGER NOT NULL)");
  d.execSQL("CREATE TABLE goal(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, target INTEGER NOT NULL, saved INTEGER NOT NULL DEFAULT 0, icon TEXT NOT NULL DEFAULT 'target')");
  d.execSQL("CREATE TABLE recur(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, kind TEXT NOT NULL, amount INTEGER NOT NULL, account INTEGER NOT NULL, cat INTEGER NOT NULL, period TEXT NOT NULL, next TEXT NOT NULL, active INTEGER NOT NULL DEFAULT 1)");
  d.execSQL("CREATE TABLE attach(id INTEGER PRIMARY KEY AUTOINCREMENT, tx INTEGER NOT NULL, path TEXT NOT NULL)");
  d.execSQL(GRP_TABLE);
  d.execSQL(FX_TABLE);
  addIndexes(d);
 }
 /** Looked-up exchange rates, so a second entry on the same day costs no network call. day is the
  *  date that was asked for, src_day the date the rate really belongs to. */
 static final String FX_TABLE = "CREATE TABLE IF NOT EXISTS fxrate(code TEXT NOT NULL, day TEXT NOT NULL, rate TEXT NOT NULL, src_day TEXT NOT NULL DEFAULT '', src TEXT NOT NULL DEFAULT '', PRIMARY KEY(code, day))";
 /** A group is a name attached to entries that already exist. It holds no money of its own: the entries keep
  *  their month, account and category, and every total stays exactly what it was. */
 static final String GRP_TABLE = "CREATE TABLE IF NOT EXISTS grp(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, colour TEXT NOT NULL DEFAULT '', created TEXT NOT NULL DEFAULT '')";
 /** Indexes for the screens that filter by account, category, person or the trash flag, and for photo lookup. Safe to run again. */
 /** ALTER TABLE ADD COLUMN is not idempotent. A half-applied upgrade, a second run or an old backup
  *  restored into a newer file must not throw and must not cost the ledger, so check first. */
 static void addCol(Db d, String col) {
  try (Cursor c = d.rawQuery("PRAGMA table_info(tx)", null)) {
   int i = c.getColumnIndex("name");
   while (c.moveToNext()) if (col.equals(c.getString(i))) return;
  }
  d.execSQL("ALTER TABLE tx ADD COLUMN " + col + " TEXT NOT NULL DEFAULT ''");
 }
 /** Same check for a column that is a number rather than text. */
 static void addColInt(Db d, String col) {
  try (Cursor c = d.rawQuery("PRAGMA table_info(tx)", null)) {
   int i = c.getColumnIndex("name");
   while (c.moveToNext()) if (col.equals(c.getString(i))) return;
  }
  d.execSQL("ALTER TABLE tx ADD COLUMN " + col + " INTEGER NOT NULL DEFAULT 0");
 }
 static void addIndexes(Db d) {
  d.execSQL("CREATE INDEX IF NOT EXISTS tx_day ON tx(day)");
  d.execSQL("CREATE INDEX IF NOT EXISTS tx_account ON tx(account)");
  d.execSQL("CREATE INDEX IF NOT EXISTS tx_cat ON tx(cat)");
  d.execSQL("CREATE INDEX IF NOT EXISTS tx_person ON tx(person)");
  d.execSQL("CREATE INDEX IF NOT EXISTS tx_dest ON tx(dest)");
  d.execSQL("CREATE INDEX IF NOT EXISTS tx_live_day ON tx(deleted, day)");
  d.execSQL("CREATE INDEX IF NOT EXISTS attach_tx ON attach(tx)");
  d.execSQL("CREATE INDEX IF NOT EXISTS tx_grp ON tx(grp)");
 }

 @Override void onUpgrade(Db d, int a, int b) {
  if (a < 2) d.execSQL("CREATE TABLE IF NOT EXISTS attach(id INTEGER PRIMARY KEY AUTOINCREMENT, tx INTEGER NOT NULL, path TEXT NOT NULL)");
  if (a < 3) { d.execSQL("ALTER TABLE tx ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0"); d.execSQL("ALTER TABLE tx ADD COLUMN tags TEXT NOT NULL DEFAULT ''"); }
  if (a < 6) { addCol(d, "fx_code"); addCol(d, "fx_rate"); addCol(d, "fx_day"); addCol(d, "fx_src"); d.execSQL(FX_TABLE); }
  if (a < 7) { d.execSQL(GRP_TABLE); addColInt(d, "grp"); }
  addIndexes(d);
 }

 String pref(String k, String def) { try (Cursor c = getReadableDatabase().rawQuery("SELECT v FROM prefs WHERE k=?", new String[]{k})) { return c.moveToFirst() ? c.getString(0) : def; } }
 void setPref(String k, String v) { ContentValues cv = new ContentValues(); cv.put("k", k); cv.put("v", v); getWritableDatabase().insertWithOnConflict("prefs", null, cv, Db.CONFLICT_REPLACE); }
 boolean flag(String k, boolean def) { return pref(k, def ? "1" : "0").equals("1"); }
 /** Any stored data changed: ask DriveBackup to mirror it (no-op when backup is off). */
 private int batching; private boolean pendingChange;
 /** Runs many writes as one transaction and tells Drive and the widget once at the end. An exception rolls everything back. */
 void batch(Runnable work) {
  Db d = getWritableDatabase(); d.beginTransaction(); batching++;
  try { work.run(); d.setTransactionSuccessful(); } finally { batching--; d.endTransaction(); }
  if (batching == 0 && pendingChange) { pendingChange = false; changed(); }
 }
 private void changed() { if (batching > 0) { pendingChange = true; return; } try { in.aicon.hisab.platform.Platform.backup().dataChanged(this); } catch (Exception e) { CrashLog.note(ctx, "Store.changed drive", e); } try { HisabWidget.refresh(ctx); } catch (Exception e) { CrashLog.note(ctx, "Store.changed widget", e); } }

 List<Acc> accounts() {
  List<Acc> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT id,name,kind,opening FROM account ORDER BY id", null)) { while (c.moveToNext()) { Acc a = new Acc(); a.id = c.getLong(0); a.name = c.getString(1); a.kind = c.getString(2); a.opening = c.getLong(3); l.add(a); } }
  return l;
 }
 long addAccount(String name, String kind, long opening) { ContentValues v = new ContentValues(); v.put("name", name); v.put("kind", kind); v.put("opening", opening); long id = getWritableDatabase().insert("account", null, v); changed(); return id; }
 void updateAccount(Acc a) { ContentValues v = new ContentValues(); v.put("name", a.name); v.put("kind", a.kind); v.put("opening", a.opening); getWritableDatabase().update("account", v, "id=?", new String[]{"" + a.id}); changed(); }
 boolean deleteAccount(long id) {
  if(accounts().size()<=1)return false;
  try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx WHERE deleted=0 AND (account=? OR dest=?)", new String[]{"" + id, "" + id})) { c.moveToFirst(); if (c.getLong(0) > 0) return false; }
  getWritableDatabase().delete("account", "id=?", new String[]{"" + id}); changed(); return true;
 }
 Acc account(long id) { for (Acc a : accounts()) if (a.id == id) return a; return null; }
 long balance(Acc a) {
  long b = a.opening;
  try (Cursor c = getReadableDatabase().rawQuery("SELECT kind,SUM(amount) FROM tx WHERE deleted=0 AND account=? GROUP BY kind", new String[]{"" + a.id})) {
   while (c.moveToNext()) { String k = c.getString(0); long sum = c.getLong(1); b += k.equals("transfer") ? -sum : sign(k) * sum; }
  }
  try (Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM tx WHERE deleted=0 AND kind='transfer' AND dest=?", new String[]{"" + a.id})) { if (c.moveToFirst()) b += c.getLong(0); }
  return b;
 }
 static int sign(String k) { return (k.equals("income") || k.equals("borrowed") || k.equals("repay_in")) ? 1 : -1; }

 List<Cat> categories(String kind) {
  List<Cat> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT id,name,kind,icon FROM category" + (kind == null ? "" : " WHERE kind=?") + " ORDER BY id", kind == null ? null : new String[]{kind})) { while (c.moveToNext()) { Cat x = new Cat(); x.id = c.getLong(0); x.name = c.getString(1); x.kind = c.getString(2); x.icon = c.getString(3); l.add(x); } }
  if (kind != null) applyOrder(l, pref("catOrder_" + kind, ""));
  return l;
 }

 /** Puts the saved order first (ids joined by commas); categories not in it keep id order at the end. */
 static void applyOrder(List<Cat> l, String saved) {
  if (saved == null || saved.isEmpty()) return;
  final List<String> order = Arrays.asList(saved.split(","));
  l.sort((p, q) -> { int a = order.indexOf("" + p.id), b = order.indexOf("" + q.id); return Integer.compare(a < 0 ? Integer.MAX_VALUE : a, b < 0 ? Integer.MAX_VALUE : b); });
 }

 /** Moves a category one place earlier (-1) or later (+1) inside its own kind; false at the end of the list. */
 boolean moveCategory(long id, int step) {
  Cat me = null; for (Cat x : categories(null)) if (x.id == id) me = x; if (me == null) return false;
  List<Cat> l = categories(me.kind); int i = -1; for (int k = 0; k < l.size(); k++) if (l.get(k).id == id) i = k;
  int j = i + step; if (i < 0 || j < 0 || j >= l.size()) return false;
  Collections.swap(l, i, j); StringBuilder sb = new StringBuilder(); for (Cat x : l) sb.append(sb.length() == 0 ? "" : ",").append(x.id);
  setPref("catOrder_" + me.kind, sb.toString()); changed(); return true;
 }
 long addCategory(String name, String kind, String icon) { ContentValues v = new ContentValues(); v.put("name", name); v.put("kind", kind); v.put("icon", icon); long id = getWritableDatabase().insert("category", null, v); changed(); return id; }
 void updateCategory(Cat x) { ContentValues v = new ContentValues(); v.put("name", x.name); v.put("icon", x.icon); getWritableDatabase().update("category", v, "id=?", new String[]{"" + x.id}); changed(); }
 /** Three statements that must land together, or a category can vanish while entries still point at it. */
 void deleteCategory(long id) { batch(() -> { Db d = getWritableDatabase(); d.update("tx", cv("cat", 0), "cat=?", new String[]{"" + id}); d.delete("budget", "cat=?", new String[]{"" + id}); d.delete("category", "id=?", new String[]{"" + id}); }); }
 Map<Long, Cat> categoryMap() { Map<Long, Cat> m = new HashMap<>(); for (Cat c : categories(null)) m.put(c.id, c); return m; }
 private static ContentValues cv(String k, long v) { ContentValues c = new ContentValues(); c.put(k, v); return c; }

 /* ---- Groups: a name over entries that already exist. No money of its own, no second ledger. ---- */

 static final class Grp { long id; String name = "", colour = "", created = ""; }

 /** Every group, newest first. */
 List<Grp> groups() {
  List<Grp> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT id,name,colour,created FROM grp ORDER BY id DESC", null)) {
   while (c.moveToNext()) { Grp g = new Grp(); g.id = c.getLong(0); g.name = c.getString(1); g.colour = c.getString(2); g.created = c.getString(3); l.add(g); }
  }
  return l;
 }

 Grp group(long id) {
  try (Cursor c = getReadableDatabase().rawQuery("SELECT id,name,colour,created FROM grp WHERE id=?", new String[]{"" + id})) {
   if (!c.moveToFirst()) return null;
   Grp g = new Grp(); g.id = c.getLong(0); g.name = c.getString(1); g.colour = c.getString(2); g.created = c.getString(3); return g;
  }
 }

 long addGroup(String name, String colour) {
  ContentValues v = new ContentValues(); v.put("name", name); v.put("colour", colour == null ? "" : colour); v.put("created", java.time.LocalDate.now().toString());
  long id = getWritableDatabase().insert("grp", null, v); changed(); return id;
 }

 void renameGroup(long id, String name) { ContentValues v = new ContentValues(); v.put("name", name); getWritableDatabase().update("grp", v, "id=?", new String[]{"" + id}); changed(); }

 void setGroupColour(long id, String colour) { ContentValues v = new ContentValues(); v.put("colour", colour == null ? "" : colour); getWritableDatabase().update("grp", v, "id=?", new String[]{"" + id}); changed(); }

 /** Puts these entries in a group, or takes them out when grpId is 0. One statement and one change notice. */
 void setGroup(List<Long> ids, long grpId) {
  if (ids == null || ids.isEmpty()) return;
  batch(() -> {
   Db d = getWritableDatabase();
   StringBuilder in = new StringBuilder();
   for (Long id : ids) { if (in.length() > 0) in.append(','); in.append(id); }
   d.execSQL("UPDATE tx SET grp=" + grpId + " WHERE id IN (" + in + ")");
  });
 }

 void setGroup(long txId, long grpId) { setGroup(java.util.Collections.singletonList(txId), grpId); }

 /** Puts these entries in another account, in one statement. For a transfer the account is the side the money left. */
 void moveToAccount(List<Long> ids, long acc) {
  if (ids == null || ids.isEmpty()) return;
  batch(() -> {
   StringBuilder in = new StringBuilder();
   for (Long id : ids) { if (in.length() > 0) in.append(','); in.append(id); }
   getWritableDatabase().execSQL("UPDATE tx SET account=" + acc + " WHERE id IN (" + in + ")");
  });
 }

 int groupCount(long grpId) {
  try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx WHERE deleted=0 AND grp=?", new String[]{"" + grpId})) { return c.moveToFirst() ? c.getInt(0) : 0; }
 }

 /** Spending and income inside the group, in paise. Summed by the database; the entries still count in their month. */
 long[] groupTotals(long grpId) {
  long spent = 0, got = 0;
  try (Cursor c = getReadableDatabase().rawQuery("SELECT kind, SUM(amount) FROM tx WHERE deleted=0 AND grp=? GROUP BY kind", new String[]{"" + grpId})) {
   while (c.moveToNext()) { if ("expense".equals(c.getString(0))) spent = c.getLong(1); else if ("income".equals(c.getString(0))) got = c.getLong(1); }
  }
  return new long[]{spent, got};
 }

 /** The group's entries, newest first. */
 List<Tx> groupTxs(long grpId) {
  List<Tx> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COLS + " FROM tx WHERE deleted=0 AND grp=? ORDER BY day DESC, id DESC", new String[]{"" + grpId})) { while (c.moveToNext()) l.add(tx(c)); }
  return l;
 }

 /** Removes the name and lets its entries go. It never deletes an entry: ungrouping and deleting entries are
  *  two separate actions, always. */
 void ungroup(long grpId) {
  batch(() -> {
   Db d = getWritableDatabase();
   d.execSQL("UPDATE tx SET grp=0 WHERE grp=" + grpId);
   d.delete("grp", "id=?", new String[]{"" + grpId});
  });
 }

 List<Person> people() {
  List<Person> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT id,name,phone FROM person ORDER BY name COLLATE NOCASE", null)) { while (c.moveToNext()) { Person p = new Person(); p.id = c.getLong(0); p.name = c.getString(1); p.phone = c.getString(2); l.add(p); } }
  return l;
 }
 long addPerson(String name, String phone) {
  phone = Phone.normalise(phone);
  for (Person p : people()) if (p.name.equalsIgnoreCase(name) && (phone.isEmpty() || p.phone.equals(phone) || p.phone.isEmpty())) { if (p.phone.isEmpty() && !phone.isEmpty()) { ContentValues v = new ContentValues(); v.put("phone", phone); getWritableDatabase().update("person", v, "id=?", new String[]{"" + p.id}); } return p.id; }
  ContentValues v = new ContentValues(); v.put("name", name); v.put("phone", phone); return getWritableDatabase().insert("person", null, v);
 }
 void updatePerson(Person p) { ContentValues v = new ContentValues(); v.put("name", p.name); v.put("phone", Phone.normalise(p.phone)); getWritableDatabase().update("person", v, "id=?", new String[]{"" + p.id}); changed(); }
 void deletePerson(long id) { Db d = getWritableDatabase(); d.delete("tx", "person=?", new String[]{"" + id}); d.delete("person", "id=?", new String[]{"" + id}); changed(); }
 /** Positive: they owe you. Negative: you owe them. */
 long net(long personId) {
  long n = 0;
  try (Cursor c = getReadableDatabase().rawQuery("SELECT kind,SUM(amount) FROM tx WHERE deleted=0 AND person=? GROUP BY kind", new String[]{"" + personId})) {
   while (c.moveToNext()) { String k = c.getString(0); long a = c.getLong(1); switch (k) { case "lent": n += a; break; case "repay_in": n -= a; break; case "borrowed": n -= a; break; case "repay_out": n += a; break; default: } }
  }
  return n;
 }

 private static Tx tx(Cursor c) { Tx t = new Tx(); t.id = c.getLong(0); t.kind = c.getString(1); t.amount = c.getLong(2); t.day = c.getString(3); t.account = c.getLong(4); t.dest = c.getLong(5); t.cat = c.getLong(6); t.note = c.getString(7); t.person = c.getLong(8); t.deleted = c.getLong(9); t.tags = c.getString(10); t.fxCode = str(c, 11); t.fxRate = str(c, 12); t.fxDay = str(c, 13); t.fxSrc = str(c, 14); t.grp = c.getLong(15); return t; }
 private static String str(Cursor c, int i) { String s = c.getString(i); return s == null ? "" : s; }
 static final String COLS = "id,kind,amount,day,account,dest,cat,note,person,deleted,tags,fx_code,fx_rate,fx_day,fx_src,grp";
 List<Tx> txs(String from, String to) {
  List<Tx> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COLS + " FROM tx WHERE deleted=0 AND day>=? AND day<=? ORDER BY day DESC, id DESC", new String[]{from, to})) { while (c.moveToNext()) l.add(tx(c)); }
  return l;
 }
 /** Spending per category between two days, summed by the database, not loaded row by row. */
 Map<Long, Long> expenseByCat(String from, String to) {
  Map<Long, Long> m = new HashMap<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT cat,SUM(amount) FROM tx WHERE deleted=0 AND kind='expense' AND day>=? AND day<=? GROUP BY cat", new String[]{from, to})) { while (c.moveToNext()) m.put(c.getLong(0), c.getLong(1)); }
  return m;
 }
 /** Income and expense totals between two days, summed by the database. Index 0 is income, 1 is expense. */
 long[] kindTotals(String from, String to) {
  long[] r = new long[2];
  try (Cursor c = getReadableDatabase().rawQuery("SELECT kind,SUM(amount) FROM tx WHERE deleted=0 AND day>=? AND day<=? GROUP BY kind", new String[]{from, to})) { while (c.moveToNext()) { String k = c.getString(0); if ("income".equals(k)) r[0] = c.getLong(1); else if ("expense".equals(k)) r[1] = c.getLong(1); } }
  return r;
 }
 /** Days that have at least one live entry between two days, without loading the entries. */
 java.util.Set<String> entryDays(String from, String to) {
  java.util.Set<String> m = new java.util.HashSet<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT DISTINCT day FROM tx WHERE deleted=0 AND day>=? AND day<=?", new String[]{from, to})) { while (c.moveToNext()) m.add(c.getString(0)); }
  return m;
 }
 /** Spending per day between two days, summed by the database. */
 Map<String, Long> expenseByDay(String from, String to) {
  Map<String, Long> m = new HashMap<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT day,SUM(amount) FROM tx WHERE deleted=0 AND kind='expense' AND day>=? AND day<=? GROUP BY day", new String[]{from, to})) { while (c.moveToNext()) m.put(c.getString(0), c.getLong(1)); }
  return m;
 }
 /** The biggest spending notes between two days, summed by the database. Ties keep a stable order. */
 java.util.LinkedHashMap<String, Long> topNotes(String from, String to, int limit) {
  java.util.LinkedHashMap<String, Long> m = new java.util.LinkedHashMap<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT note,SUM(amount) s FROM tx WHERE deleted=0 AND kind='expense' AND note<>'' AND day>=? AND day<=? GROUP BY note ORDER BY s DESC, note LIMIT " + limit, new String[]{from, to})) { while (c.moveToNext()) m.put(c.getString(0), c.getLong(1)); }
  return m;
 }
 /** Income and expense per month for a run of months starting at the given month. Index 0 is income, 1 is expense; each array has n slots. */
 long[][] monthlyTotals(java.time.YearMonth first, int n) {
  long[][] r = new long[2][n];
  try (Cursor c = getReadableDatabase().rawQuery("SELECT substr(day,1,7),kind,SUM(amount) FROM tx WHERE deleted=0 AND day>=? AND day<=? GROUP BY 1,2", new String[]{Fmt.from(first), Fmt.to(first.plusMonths(n - 1))})) {
   while (c.moveToNext()) { int idx; try { idx = (int) java.time.temporal.ChronoUnit.MONTHS.between(first, java.time.YearMonth.parse(c.getString(0))); } catch (Exception e) { continue; } if (idx < 0 || idx >= n) continue; if ("income".equals(c.getString(1))) r[0][idx] += c.getLong(2); else if ("expense".equals(c.getString(1))) r[1][idx] += c.getLong(2); }
  }
  return r;
 }
 /** Spending per account between two days, summed by the database. */
 Map<Long, Long> expenseByAccount(String from, String to) {
  Map<Long, Long> m = new HashMap<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT account,SUM(amount) FROM tx WHERE deleted=0 AND kind='expense' AND day>=? AND day<=? GROUP BY account", new String[]{from, to})) { while (c.moveToNext()) m.put(c.getLong(0), c.getLong(1)); }
  return m;
 }
 long expenseSum(String from, String to) {
  try (Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM tx WHERE deleted=0 AND kind='expense' AND day>=? AND day<=?", new String[]{from, to})) { return c.moveToFirst() ? c.getLong(0) : 0; }
 }
 /** Spare change if every expense rounded up to the next step. */
 long roundUpPot(long step) {
  if (step <= 0) return 0;
  try (Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(?-(amount%?)),0) FROM tx WHERE deleted=0 AND kind='expense' AND (amount%?)>0", new String[]{"" + step, "" + step, "" + step})) { return c.moveToFirst() ? c.getLong(0) : 0; }
 }
 /** A WHERE clause with its arguments, so lists can be filtered and paged by the database. */
 static final class Filter { final StringBuilder sql = new StringBuilder("deleted=0"); final List<String> args = new ArrayList<>(); Filter and(String clause, String... a) { sql.append(" AND ").append(clause); args.addAll(Arrays.asList(a)); return this; } String[] argv() { return args.toArray(new String[0]); } }
 long count(Filter f) { try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx WHERE " + f.sql, f.argv())) { return c.moveToFirst() ? c.getLong(0) : 0; } }
 List<Tx> page(Filter f, int limit) {
  List<Tx> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COLS + " FROM tx WHERE " + f.sql + " ORDER BY day DESC, id DESC LIMIT " + limit, f.argv())) { while (c.moveToNext()) l.add(tx(c)); }
  return l;
 }
 /** Spending per day for the days on the shown page, using the same filter. */
 Map<String, Long> dayExpense(Filter f, List<Tx> shown) {
  Map<String, Long> m = new HashMap<>(); if (shown.isEmpty()) return m;
  List<String> a = new ArrayList<>(f.args); a.add(shown.get(shown.size() - 1).day); a.add(shown.get(0).day);
  try (Cursor c = getReadableDatabase().rawQuery("SELECT day,SUM(amount) FROM tx WHERE " + f.sql + " AND kind='expense' AND day>=? AND day<=? GROUP BY day", a.toArray(new String[0]))) { while (c.moveToNext()) m.put(c.getString(0), c.getLong(1)); }
  return m;
 }
 long sumKind(String kind, String from, String to) {
  try (Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM tx WHERE deleted=0 AND kind=? AND day>=? AND day<=?", new String[]{kind, from, to})) { return c.moveToFirst() ? c.getLong(0) : 0; }
 }
 /** Spending by day of the month across a range, for the calendar view. */
 Map<Integer, Long> spendByDay(String from, String to) {
  Map<Integer, Long> m = new HashMap<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT CAST(substr(day,9,2) AS INTEGER),SUM(amount) FROM tx WHERE deleted=0 AND kind='expense' AND day>=? AND day<=? GROUP BY 1", new String[]{from, to})) { while (c.moveToNext()) m.put((int) c.getLong(0), c.getLong(1)); }
  return m;
 }
 List<Tx> txsOfPerson(long person) {
  List<Tx> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COLS + " FROM tx WHERE deleted=0 AND person=? ORDER BY day DESC, id DESC", new String[]{"" + person})) { while (c.moveToNext()) l.add(tx(c)); }
  return l;
 }
 /** Distinct tags across every entry (bin included), each with its use count, sorted A to Z. */
 List<String[]> tagCounts() {
  Map<String, Integer> m = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
  try (Cursor c = getReadableDatabase().rawQuery("SELECT tags FROM tx WHERE tags <> ''", null)) {
   while (c.moveToNext()) for (String t : c.getString(0).split(",")) { String n = t.trim(); if (!n.isEmpty()) m.merge(n, 1, Integer::sum); }
  }
  List<String[]> out = new ArrayList<>(); for (Map.Entry<String, Integer> e : m.entrySet()) out.add(new String[]{e.getKey(), "" + e.getValue()});
  return out;
 }

 /** Renames a tag on every entry that uses it; naming an existing tag merges them. */
 void renameTag(String from, String to) { retag(from.trim(), to.trim()); }

 /** Takes a tag off every entry that uses it; the entries themselves stay. */
 void dropTag(String tag) { retag(tag.trim(), null); }

 private void retag(String from, String to) {
  if (from.isEmpty() || (to != null && (to.isEmpty() || to.equalsIgnoreCase(from)))) return;
  List<Long> ids = new ArrayList<>(); List<String> vals = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT id, tags FROM tx WHERE tags <> ''", null)) {
   while (c.moveToNext()) {
    List<String> parts = new ArrayList<>(); boolean hit = false;
    for (String t : c.getString(1).split(",")) {
     String n = t.trim(); if (n.isEmpty()) continue;
     if (n.equalsIgnoreCase(from)) { hit = true; if (to != null) n = to; else continue; }
     boolean dup = false; for (String x : parts) if (x.equalsIgnoreCase(n)) { dup = true; break; }
     if (!dup) parts.add(n);
    }
    if (hit) { ids.add(c.getLong(0)); vals.add(android.text.TextUtils.join(", ", parts)); }
   }
  }
  if (!ids.isEmpty()) batch(() -> { for (int i = 0; i < ids.size(); i++) { ContentValues v = new ContentValues(); v.put("tags", vals.get(i)); getWritableDatabase().update("tx", v, "id=?", new String[]{"" + ids.get(i)}); } });
 }

 List<Tx> recent(int n) {
  List<Tx> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COLS + " FROM tx WHERE deleted=0 ORDER BY day DESC, id DESC LIMIT " + n, null)) { while (c.moveToNext()) l.add(tx(c)); }
  return l;
 }
 Tx txById(long id) { try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COLS + " FROM tx WHERE id=?", new String[]{"" + id})) { return c.moveToFirst() ? tx(c) : null; } }
 long save(Tx t) {
  ContentValues v = new ContentValues(); v.put("kind", t.kind); v.put("amount", t.amount); v.put("day", t.day); v.put("account", t.account); v.put("dest", t.dest); v.put("cat", t.cat); v.put("note", t.note == null ? "" : t.note); v.put("person", t.person); v.put("tags", t.tags == null ? "" : t.tags);
  v.put("grp", t.grp);
  v.put("fx_code", t.fxCode == null ? "" : t.fxCode); v.put("fx_rate", t.fxRate == null ? "" : t.fxRate); v.put("fx_day", t.fxDay == null ? "" : t.fxDay); v.put("fx_src", t.fxSrc == null ? "" : t.fxSrc);
  long id;
  if (t.id > 0) { getWritableDatabase().update("tx", v, "id=?", new String[]{"" + t.id}); id = t.id; }
  else id = getWritableDatabase().insert("tx", null, v);
  changed();
  return id;
 }
 /** Removes an entry with its photo rows, and deletes a photo file only when nothing else still points at it.
  *  A trashed entry keeps its own rows and files, so the Trash and Undo still have what they need. */
 void deleteTx(long id) {
  Db d = getWritableDatabase();
  List<String> paths = new ArrayList<>();
  try (Cursor c = d.rawQuery("SELECT path FROM attach WHERE tx=?", new String[]{"" + id})) { while (c.moveToNext()) paths.add(c.getString(0)); }
  d.delete("attach", "tx=?", new String[]{"" + id});
  d.delete("tx", "id=?", new String[]{"" + id});
  for (String p : paths) {
   if (p == null || p.isEmpty()) continue;
   boolean used = false;
   try (Cursor c = d.rawQuery("SELECT COUNT(*) FROM attach WHERE path=?", new String[]{p})) { used = c.moveToFirst() && c.getLong(0) > 0; }
   if (used) continue;
   try { new java.io.File(p).delete(); } catch (Exception ignored) {}
  }
  changed();
 }
 /** Sets the category of many entries in one pass: each pair is {entry id, category id}. */
 void applyCategories(List<long[]> pairs) { batch(() -> { Db d = getWritableDatabase(); for (long[] p : pairs) d.update("tx", cv("cat", p[1]), "id=?", new String[]{"" + p[0]}); }); }
 void trashTx(long id) { getWritableDatabase().update("tx", cv("deleted", System.currentTimeMillis()), "id=?", new String[]{"" + id}); changed(); }
 /** Trashes many entries with a few statements, 500 ids at a time. Calls back with the running count. */
 void trashMany(List<Long> ids, java.util.function.IntConsumer progress) {
  long now = System.currentTimeMillis(); Db d = getWritableDatabase();
  for (int i = 0; i < ids.size(); i += 500) {
   List<Long> part = ids.subList(i, Math.min(ids.size(), i + 500)); StringBuilder in = new StringBuilder();
   for (Long id : part) in.append(in.length() == 0 ? "" : ",").append(id.longValue());
   d.execSQL("UPDATE tx SET deleted=? WHERE id IN (" + in + ")", new Object[]{now});
   if (progress != null) progress.accept(i + part.size());
  }
  if (!ids.isEmpty()) changed();
 }
 void restoreTx(long id) { getWritableDatabase().update("tx", cv("deleted", 0), "id=?", new String[]{"" + id}); changed(); }
 List<Tx> trash() { List<Tx> l = new ArrayList<>(); try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COLS + " FROM tx WHERE deleted>0 ORDER BY deleted DESC", null)) { while (c.moveToNext()) l.add(tx(c)); } return l; }
 int trashCount() { try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx WHERE deleted>0", null)) { c.moveToFirst(); return c.getInt(0); } }
 /** One page of the Trash, newest first, so a huge Trash never loads at once. */
 List<Tx> trashPage(int limit, int offset) { List<Tx> l = new ArrayList<>(); try (Cursor c = getReadableDatabase().rawQuery("SELECT " + COLS + " FROM tx WHERE deleted>0 ORDER BY deleted DESC, id DESC LIMIT ? OFFSET ?", new String[]{"" + limit, "" + offset})) { while (c.moveToNext()) l.add(tx(c)); } return l; }
 /** Puts every trashed entry back with one statement. Returns how many. */
 int restoreAllTrash() { int n = trashCount(); getWritableDatabase().execSQL("UPDATE tx SET deleted=0 WHERE deleted>0"); if (n > 0) changed(); return n; }
 /** Photo paths of trashed entries, read before they are removed for good. */
 List<String> trashAttachmentPaths() { List<String> l = new ArrayList<>(); try (Cursor c = getReadableDatabase().rawQuery("SELECT path FROM attach WHERE tx IN (SELECT id FROM tx WHERE deleted>0)", null)) { while (c.moveToNext()) l.add(c.getString(0)); } return l; }
 /** Removes every trashed entry and its attachment rows with two statements. Returns how many. */
 int emptyTrash() { int n = trashCount(); Db d = getWritableDatabase(); d.execSQL("DELETE FROM attach WHERE tx IN (SELECT id FROM tx WHERE deleted>0)"); d.execSQL("DELETE FROM tx WHERE deleted>0"); if (n > 0) changed(); return n; }
 /** Hard-deletes entries trashed more than 30 days ago. Returns their ids so callers can clean attachment files. */
 List<Long> purgeTrash() {
  List<Long> ids = new ArrayList<>(); long cutoff = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000; String[] arg = {"" + cutoff};
  try (Cursor c = getReadableDatabase().rawQuery("SELECT id FROM tx WHERE deleted>0 AND deleted<?", arg)) { while (c.moveToNext()) ids.add(c.getLong(0)); }
  if (ids.isEmpty()) return ids;
  Db d = getWritableDatabase(); d.beginTransaction();
  try { d.execSQL("DELETE FROM attach WHERE tx IN (SELECT id FROM tx WHERE deleted>0 AND deleted<?)", arg); d.execSQL("DELETE FROM tx WHERE deleted>0 AND deleted<?", arg); d.setTransactionSuccessful(); } finally { d.endTransaction(); }
  changed();
  return ids;
 }
 /** A cached rate for this currency and asked-for date: {rate, the date it belongs to, source}, or null. */
 String[] fxRate(String code, String day) {
  try (Cursor c = getReadableDatabase().rawQuery("SELECT rate,src_day,src FROM fxrate WHERE code=? AND day=?", new String[]{code, day})) {
   return c.moveToFirst() ? new String[]{c.getString(0), c.getString(1), c.getString(2)} : null;
  }
 }
 /** Keeps a looked-up rate so the same currency and date never costs a second call. */
 void fxRemember(String code, String day, String rate, String realDay, String src) {
  ContentValues v = new ContentValues(); v.put("code", code); v.put("day", day); v.put("rate", rate); v.put("src_day", realDay == null ? "" : realDay); v.put("src", src == null ? "" : src);
  getWritableDatabase().insertWithOnConflict("fxrate", null, v, Db.CONFLICT_REPLACE);
 }

 List<Att> attachments(long tx) { List<Att> l = new ArrayList<>(); try (Cursor c = getReadableDatabase().rawQuery("SELECT id,path FROM attach WHERE tx=? ORDER BY id", new String[]{"" + tx})) { while (c.moveToNext()) { Att x = new Att(); x.id = c.getLong(0); x.tx = tx; x.path = c.getString(1); l.add(x); } } return l; }
 long addAttach(long tx, String path) { ContentValues v = new ContentValues(); v.put("tx", tx); v.put("path", path); long id = getWritableDatabase().insert("attach", null, v); changed(); return id; }
 void removeAttach(long id) { getWritableDatabase().delete("attach", "id=?", new String[]{"" + id}); changed(); }
 void removeAttachFor(long tx) { getWritableDatabase().delete("attach", "tx=?", new String[]{"" + tx}); changed(); }
 void removeAttachAll() { getWritableDatabase().delete("attach", null, null); }
 boolean hasData() { try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM tx WHERE deleted=0", null)) { c.moveToFirst(); return c.getLong(0) > 0; } }

 Map<Long, Long> budgets() { Map<Long, Long> m = new LinkedHashMap<>(); try (Cursor c = getReadableDatabase().rawQuery("SELECT cat,amount FROM budget ORDER BY amount DESC", null)) { while (c.moveToNext()) m.put(c.getLong(0), c.getLong(1)); } return m; }
 /** Optional weekly limit for a category, in minor units; 0 when none. */
 long weeklyLimit(long cat) { try { return Long.parseLong(pref("weekly:" + cat, "0")); } catch (Exception e) { return 0; } }
 void setWeeklyLimit(long cat, long amount) { setPref("weekly:" + cat, "" + Math.max(0, amount)); changed(); }
 boolean rollover(long cat) { return flag("rollover:" + cat, false); }
 void setRollover(long cat, boolean on) { setPref("rollover:" + cat, on ? "1" : "0"); changed(); }
 long spentIn(long cat, String from, String to) {
  try (Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM tx WHERE deleted=0 AND kind='expense' AND cat=? AND day>=? AND day<=?", new String[]{"" + cat, from, to})) { return c.moveToFirst() ? c.getLong(0) : 0; }
 }
 /** Spent this Monday-to-Sunday week in a category. */
 long weekSpent(long cat, LocalDate today) { LocalDate mon = today.minusDays(today.getDayOfWeek().getValue() - 1); return spentIn(cat, mon.toString(), mon.plusDays(6).toString()); }
 /** Unspent budget left over from the previous month, when rollover is on for the category. */
 long carry(long cat, YearMonth ym) {
  if (!rollover(cat)) return 0;
  Long lim = budgets().get(cat); if (lim == null || lim <= 0) return 0;
  YearMonth prev = ym.minusMonths(1);
  return Math.max(0, lim - spentIn(cat, prev.atDay(1).toString(), prev.atEndOfMonth().toString()));
 }
 /** Monthly limit plus any rolled-over amount. */
 long effectiveLimit(long cat, YearMonth ym) { Long lim = budgets().get(cat); return lim == null || lim <= 0 ? 0 : lim + carry(cat, ym); }
 void setBudget(long cat, long amount) { if (amount <= 0) { getWritableDatabase().delete("budget", "cat=?", new String[]{"" + cat}); changed(); return; } ContentValues v = new ContentValues(); v.put("cat", cat); v.put("amount", amount); getWritableDatabase().insertWithOnConflict("budget", null, v, Db.CONFLICT_REPLACE); changed(); }

 List<Goal> goals() { List<Goal> l = new ArrayList<>(); try (Cursor c = getReadableDatabase().rawQuery("SELECT id,name,target,saved,icon FROM goal ORDER BY id", null)) { while (c.moveToNext()) { Goal g = new Goal(); g.id = c.getLong(0); g.name = c.getString(1); g.target = c.getLong(2); g.saved = c.getLong(3); g.icon = c.getString(4); l.add(g); } } return l; }
 long saveGoal(Goal g) { ContentValues v = new ContentValues(); v.put("name", g.name); v.put("target", g.target); v.put("saved", g.saved); v.put("icon", g.icon == null ? "target" : g.icon); long id; if (g.id > 0) { getWritableDatabase().update("goal", v, "id=?", new String[]{"" + g.id}); id = g.id; } else id = getWritableDatabase().insert("goal", null, v); changed(); return id; }
 void deleteGoal(long id) { getWritableDatabase().delete("goal", "id=?", new String[]{"" + id}); changed(); }

 List<Rec> recurring() {
  List<Rec> l = new ArrayList<>();
  try (Cursor c = getReadableDatabase().rawQuery("SELECT id,title,kind,amount,account,cat,period,next,active FROM recur ORDER BY next", null)) { while (c.moveToNext()) { Rec r = new Rec(); r.id = c.getLong(0); r.title = c.getString(1); r.kind = c.getString(2); r.amount = c.getLong(3); r.account = c.getLong(4); r.cat = c.getLong(5); r.period = c.getString(6); r.next = c.getString(7); r.active = c.getInt(8) == 1; l.add(r); } }
  return l;
 }
 long saveRec(Rec r) { ContentValues v = new ContentValues(); v.put("title", r.title); v.put("kind", r.kind); v.put("amount", r.amount); v.put("account", r.account); v.put("cat", r.cat); v.put("period", r.period); v.put("next", r.next); v.put("active", r.active ? 1 : 0); long id; if (r.id > 0) { getWritableDatabase().update("recur", v, "id=?", new String[]{"" + r.id}); id = r.id; } else id = getWritableDatabase().insert("recur", null, v); changed(); return id; }
 void deleteRec(long id) { getWritableDatabase().delete("recur", "id=?", new String[]{"" + id}); changed(); }
 /** Next due date. Monthly and yearly repeats keep the original day of the month: 31 Jan goes to 28 Feb, then back to 31 Mar. */
 static String advance(String day, String period, int anchor) {
  LocalDate d = Fmt.dateOr(day, LocalDate.now());
  if (period.equals("weekly")) return d.plusWeeks(1).toString();
  LocalDate n = period.equals("yearly") ? d.plusYears(1) : d.plusMonths(1);
  return n.withDayOfMonth(Math.min(Math.max(anchor, 1), n.lengthOfMonth())).toString();
 }
 /** The day of month the schedule started on. It is remembered only while the stored next date is the one we produced, so editing the date resets it. */
 String nextFor(Rec r) {
  int anchor = Fmt.dateOr(r.next, LocalDate.now()).getDayOfMonth(); String[] kept = pref("recDay:" + r.id, "").split("\\|");
  if (kept.length == 2 && kept[1].equals(r.next)) try { anchor = Math.max(anchor, Integer.parseInt(kept[0])); } catch (Exception e) {}
  String n = advance(r.next, r.period, anchor); setPref("recDay:" + r.id, anchor + "|" + n); return n;
 }
 /** Adds the entry for the due date and moves the schedule forward. */
 void confirm(Rec r) {
  Tx t = new Tx(); t.kind = r.kind; t.amount = r.amount; t.day = r.next; t.account = r.account; t.cat = r.cat; t.note = r.title; save(t);
  r.next = nextFor(r); saveRec(r);
 }
 void skip(Rec r) { r.next = nextFor(r); saveRec(r); }

 /** One-time pass: normalise phone numbers saved before the +91 fix. */
 void normalisePhones() {
  if (flag("phoneFixV1", false)) return;
  for (Person p : people()) { String n = Phone.normalise(p.phone); if (!n.equals(p.phone)) { ContentValues v = new ContentValues(); v.put("phone", n); getWritableDatabase().update("person", v, "id=?", new String[]{"" + p.id}); } }
  setPref("phoneFixV1", "1");
 }

 void wipe() { Db d = getWritableDatabase(); for (String t : new String[]{"tx", "budget", "goal", "recur", "person", "category", "account", "grp"}) d.delete(t, null, null); setPref("sample", "0"); }
 void seedBasics() {
  if (!categories(null).isEmpty()) return;
  batch(this::seedCategoriesAndAccounts);
 }
 /** The starting categories and two empty accounts, written as one transaction. */
 private void seedCategoriesAndAccounts() {
  String[][] ex = {{"Food", "food"}, {"Groceries", "groceries"}, {"Transport", "transport"}, {"Fuel", "fuel"}, {"Shopping", "shopping"}, {"Bills", "bills"}, {"Health", "health"}, {"Fun", "fun"}, {"Education", "education"}, {"Travel", "travel"}, {"Other", "other"}};
  for (String[] e : ex) addCategory(e[0], "expense", e[1]);
  String[][] in = {{"Salary", "coin"}, {"Gift", "gift"}, {"Other income", "other"}};
  for (String[] e : in) addCategory(e[0], "income", e[1]);
  if (accounts().isEmpty()) { addAccount("Cash", "cash", 0); addAccount("Bank", "bank", 0); }
 }
}
