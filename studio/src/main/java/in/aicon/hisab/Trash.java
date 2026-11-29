package in.aicon.hisab;

import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.List;

/** Entries deleted in the last 30 days. Restorable until they age out; older ones are removed for good. Shown a page at a time so a huge Trash opens fast. */
final class Trash {
 private Trash() {}
 static final int PAGE = 50;

 /** Removes entries trashed over 30 days ago, with their attachment files. Lists the photo folder once, not once per entry. */
 static void purge(MainActivity a) {
  try {
   List<Long> ids = a.db.purgeTrash();
   if (ids.isEmpty()) return;
   File d = Attach.dir(a); File[] all = d == null ? null : d.listFiles();
   if (all == null || all.length == 0) return;
   java.util.Set<String> gone = new java.util.HashSet<>(); for (long id : ids) gone.add("att-" + id + "-");
   for (File f : all) { String n = f.getName(); int dash = n.indexOf('-', 4); if (n.startsWith("att-") && dash > 0 && gone.contains(n.substring(0, dash + 1))) f.delete(); }
  } catch (Exception e) { CrashLog.note(a, "Trash.purge", e); }
 }

 static void open(MainActivity a) {
  Kit.page(a, "Trash bin", null, null, c -> {
   c.addView(Ui.text(a, "Deleted entries stay here for 30 days, then they are removed for good. Restoring puts an entry back exactly as it was, photos included.", 14, Ui.muted, false), Ui.lpm(-1, -2, 0, 12, 0, 12));
   int total = a.db.trashCount();
   if (total == 0) { c.addView(Kit.empty(a, "search", "Nothing in the bin", "Entries you delete will wait here for 30 days.")); return; }
   c.addView(Ui.text(a, total + " " + L.t("entries in the Trash"), 14.5f, Ui.ink, true), Ui.lpm(-1, -2, 0, 0, 0, 10));
   c.addView(bulkRow(a, total), Ui.lpm(-1, -2, 0, 0, 0, 12));
   LinearLayout card = Ui.card(a); card.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(4)); card.setTag("trashList");
   c.addView(card); showMore(a, c, card, 0, total);
  });
 }

 /** Adds the next page of rows, and a Show more button while rows remain. */
 static void showMore(MainActivity a, LinearLayout page, LinearLayout card, int from, int total) {
  java.util.Map<Long, Store.Cat> cats = a.db.categoryMap(); java.util.Map<Long, Store.Person> people = Kit.peopleMap(a.db);
  List<Store.Tx> items = a.db.trashPage(PAGE, from);
  for (Store.Tx t : items) { if (card.getChildCount() > 0) card.addView(Ui.divider(a)); card.addView(row(a, t, cats, people)); }
  final int next = from + items.size();
  if (next < total && !items.isEmpty()) {
   TextView more = Ui.button(a, "Show more", false); more.setTag("trashMore"); page.addView(more, Ui.lpm(-1, -2, 0, 12, 0, 12));
   Ui.tap(more, () -> { page.removeView(more); showMore(a, page, card, next, total); });
  }
 }

 private static LinearLayout row(MainActivity a, Store.Tx t, java.util.Map<Long, Store.Cat> cats, java.util.Map<Long, Store.Person> people) {
  LinearLayout row = Ui.row(a); row.setPadding(0, Ui.dp(10), 0, Ui.dp(10));
  row.addView(Ui.badge(a, Kit.iconOf(t, cats), 40, Ui.surface2, Ui.ink), Ui.lpm(Ui.dp(40), Ui.dp(40), 0, 0, 12, 0));
  LinearLayout mid = Ui.col(a); mid.addView(Ui.text(a, Kit.titleOf(t, cats, people), 14.5f, Ui.ink, true));
  mid.addView(Ui.text(a, Fmt.dayLabel(t.day) + " - " + Fmt.money(t.amount), 12.5f, Ui.muted, false)); row.addView(mid, Ui.weight(1));
  TextView re = Ui.button(a, "Restore", false); re.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8)); row.addView(re, Ui.lpm(-2, -2, 4, 0, 0, 0));
  TextView del = Ui.button(a, "Delete", false); del.setTextColor(Ui.neg); del.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8)); row.addView(del, Ui.lpm(-2, -2, 4, 0, 4, 0));
  Ui.tap(re, () -> { a.db.restoreTx(t.id); a.closeAll(); a.refresh(); a.toast("Entry restored", null); });
  Ui.tap(del, () -> { Attach.removeAll(a, t.id); a.db.deleteTx(t.id); a.closeAll(); a.refresh(); a.toast("Deleted for good", null); });
  return row;
 }

 private static LinearLayout bulkRow(MainActivity a, int total) {
  LinearLayout r = Ui.row(a);
  TextView all = Ui.button(a, "Restore all", false), empty = Ui.button(a, "Empty the Trash", false); empty.setTextColor(Ui.neg); all.setTag("trashRestoreAll"); empty.setTag("trashEmpty");
  r.addView(all, Ui.lpm(0, -2, 0, 0, 6, 0)); ((LinearLayout.LayoutParams) all.getLayoutParams()).weight = 1; r.addView(empty, Ui.lpm(0, -2, 6, 0, 0, 0)); ((LinearLayout.LayoutParams) empty.getLayoutParams()).weight = 1;
  Ui.tap(all, () -> Sheets.confirm(a, "Restore everything?", "All " + total + " entries in the Trash go back to your ledger.", "Restore all", () -> restoreAll(a)));
  Ui.tap(empty, () -> Sheets.confirm(a, "Empty the Trash?", "All " + total + " entries in the Trash are removed for good, photos included. A safety copy is saved first, so Undo works for 24 hours.", "Empty the Trash", () -> emptyAll(a)));
  return r;
 }

 /** Puts back every trashed entry off the main thread. Undo covers it. */
 static void restoreAll(MainActivity a) {
  Undo.runOff(a, "restore trash", "Restoring entries", h -> { int n = a.db.restoreAllTrash(); return "Restored " + n + " entries."; });
 }

 /** Removes every trashed entry and its photo files off the main thread. A safety copy comes first. */
 static void emptyAll(MainActivity a) {
  Undo.runOff(a, "empty trash", "Emptying the Trash", h -> {
   List<String> photos = a.db.trashAttachmentPaths(); h.set("Removing entries...");
   int n = a.db.emptyTrash();
   for (String p : photos) new File(p).delete();
   return "Removed " + n + " entries for good.";
  });
 }
}
