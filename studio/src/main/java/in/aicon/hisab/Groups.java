/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.util.*;

/**
 * Groups: a name over entries that already exist. A group never moves money and never takes an entry with it,
 * so ungrouping and deleting entries stay two separate actions, always.
 */
final class Groups {
 private Groups() {}

 /** Offered on the first use, as suggestions rather than the only options. After that his own names come first. */
 static final String[] PRESETS = {"Trip", "Party", "Wedding", "Moving house"};

 /** His own recent group names first, then the presets he has not used yet. */
 static List<String> suggestions(Store db) {
  List<String> out = new ArrayList<>();
  for (Store.Grp g : db.groups()) if (!out.contains(g.name)) out.add(g.name);
  for (String p : PRESETS) if (!out.contains(p)) out.add(p);
  return out;
 }

 /** The bar's Group action: put every ticked entry in a group, an old one or a new one. */
 static void assign(MainActivity a, Set<Long> ids) {
  if (ids.isEmpty()) return;
  final List<Store.Grp> gs = a.db.groups();
  LinearLayout c = Sheets.sheetBody(a, "Add to a group");
  for (final Store.Grp g : gs) {
   LinearLayout r = Ui.row(a); r.setGravity(Gravity.CENTER_VERTICAL);
   r.setPadding(Ui.dp(10), Ui.dp(12), Ui.dp(10), Ui.dp(12));
   r.addView(dot(a, g.colour), Ui.lpm(Ui.dp(26), Ui.dp(26), 0, 0, 14, 0));
   LinearLayout m = Ui.col(a);
   m.addView(Ui.text(a, g.name, 16, Ui.ink, false));
   m.addView(Ui.text(a, a.db.groupCount(g.id) + " " + L.t("entries in this group"), 12.5f, Ui.muted, false));
   r.addView(m, Ui.weight(1));
   r.setTag("groupRow" + g.id);
   Ui.tap(r, () -> {
    a.db.setGroup(new ArrayList<>(ids), g.id);
    a.closeAll(); a.clearSelect();
    a.toast(ids.size() == 1 ? L.t("Moved to") + " " + g.name : ids.size() + " " + L.t("entries moved to") + " " + g.name, null);
   });
   c.addView(r);
  }
  TextView ng = Ui.button(a, L.t("New group"), true);
  c.addView(ng, Ui.lpm(-1, -2, 0, gs.isEmpty() ? 4 : 14, 0, 0));
  Ui.tap(ng, () -> a.swap(() -> create(a, ids)));
  Sheets.show(a, c);
 }

 /** A new group: one name and one optional colour. The name is a suggestion he can overwrite. */
 static void create(MainActivity a, Set<Long> ids) {
  LinearLayout c = Sheets.sheetBody(a, "New group");
  final EditText name = Sheets.field(a, "Group name", "", Sheets.TEXT);
  c.addView(name, Ui.lpm(-1, -2, 0, 6, 0, 0));

  HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false);
  LinearLayout chips = Ui.row(a); chips.setPadding(0, Ui.dp(10), 0, 0);
  for (final String s : suggestions(a.db)) {
   TextView p = Ui.pill(a, s, false);
   chips.addView(p, Ui.lpm(-2, -2, 0, 0, 8, 0));
   Ui.tap(p, () -> { name.setText(s); name.setSelection(name.getText().length()); });
  }
  hs.addView(chips); c.addView(hs);

  c.addView(Ui.text(a, L.t("Colour"), 13, Ui.muted, true), Ui.lpm(-2, -2, 0, 16, 0, 0));
  final String[] colour = {""};
  HorizontalScrollView cs = new HorizontalScrollView(a); cs.setHorizontalScrollBarEnabled(false);
  LinearLayout swatches = Ui.row(a); swatches.setPadding(0, Ui.dp(10), 0, 0);
  final List<View> marks = new ArrayList<>();
  for (final String cn : COLOURS) {
   FrameLayout sw = Ui.badge(a, "check", 34, cn.isEmpty() ? Ui.surface2 : Ui.accentFor(a, cn), cn.isEmpty() ? Ui.muted : Ui.onAccent);
   sw.setContentDescription(cn.isEmpty() ? L.t("No colour") : L.t(cn));
   sw.setAlpha(cn.isEmpty() ? 1f : 0.55f);
   marks.add(sw);
   swatches.addView(sw, Ui.lpm(Ui.dp(34), Ui.dp(34), 0, 0, 10, 0));
   Ui.tap(sw, () -> {
    colour[0] = cn;
    for (int i = 0; i < COLOURS.length; i++) marks.get(i).setAlpha(COLOURS[i].equals(cn) ? 1f : 0.55f);
   });
  }
  cs.addView(swatches); c.addView(cs);

  TextView save = Ui.button(a, L.t("Create group"), true);
  c.addView(save, Ui.lpm(-1, -2, 0, 18, 0, 0));
  Ui.tap(save, () -> {
   String n = name.getText().toString().trim();
   if (n.isEmpty()) { a.toast("Give the group a name", null); return; }
   long id = a.db.addGroup(n, colour[0]);
   a.db.setGroup(new ArrayList<>(ids), id);
   a.closeAll(); a.clearSelect();
   a.toast(L.t("Group created"), null);
  });
  Sheets.show(a, c);
 }

 /** The palette he already has, plus no colour at all. */
 static final String[] COLOURS = {"", "Lime", "Sky", "Lilac", "Mint", "Rose", "Sand", "Teal", "Coral", "Lavender", "Sage"};

 static View dot(MainActivity a, String colour) {
  View v = new View(a);
  v.setBackground(Ui.shape(colour == null || colour.isEmpty() ? Ui.line : Ui.accentFor(a, colour), 13));
  return v;
 }

 /** The group's own page: what it adds up to, when it runs, and every entry in it. */
 static void open(MainActivity a, long id) {
  final Store.Grp g = a.db.group(id);
  if (g == null) return;
  final long[] totals = a.db.groupTotals(id);
  final List<Store.Tx> rows = a.db.groupTxs(id);
  final Map<Long, Store.Cat> cats = a.db.categoryMap(); final Map<Long, Store.Acc> accs = Kit.accMap(a.db); final Map<Long, Store.Person> people = Kit.peopleMap(a.db);
  Kit.page(a, g.name, "edit", () -> menu(a, id), c -> {
   LinearLayout card = Ui.card(a); card.setTag("groupSummary");
   card.setPadding(Ui.dp(18), Ui.dp(16), Ui.dp(18), Ui.dp(16));
   LinearLayout head = Ui.row(a); head.setGravity(Gravity.CENTER_VERTICAL);
   head.addView(dot(a, g.colour), Ui.lpm(Ui.dp(12), Ui.dp(12), 0, 0, 10, 0));
   head.addView(Ui.text(a, rows.size() + " " + L.t("entries in this group"), 13.5f, Ui.muted, true), Ui.weight(1));
   card.addView(head);
   TextView total = Ui.big(a, Fmt.money(totals[0]), 26, Ui.ink); total.setTag("groupTotal");
   total.setPadding(0, Ui.dp(10), 0, 0); card.addView(total);
   String span = rows.isEmpty() ? "" : Fmt.shortDate(rows.get(rows.size() - 1).day) + " - " + Fmt.shortDate(rows.get(0).day);
   card.addView(Ui.text(a, span.isEmpty() ? L.t("No entries yet") : span, 13, Ui.muted, false), Ui.lpm(-2, -2, 0, 6, 0, 0));
   c.addView(card, Ui.lpm(-1, -2, 0, 8, 0, 0));

   if (rows.isEmpty()) {
    LinearLayout em = Ui.card(a); em.addView(Kit.empty(a, "people", L.t("Nothing in this group yet"), L.t("Hold entries in the Ledger and choose Group to put them here."))); c.addView(em, Ui.lpm(-1, -2, 0, 14, 0, 0));
    return;
   }
   LinearLayout list = Ui.card(a); list.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(4)); list.setTag("groupRows");
   for (int i = 0; i < rows.size(); i++) {
    final Store.Tx t = rows.get(i);
    if (i > 0) list.addView(Ui.divider(a));
    View r = Kit.txRow(a, t, cats, accs, people, true);
    r.setOnLongClickListener(v -> { removeMenu(a, id, t); Ui.buzzTick(v); return true; });
    list.addView(r);
   }
   c.addView(list, Ui.lpm(-1, -2, 0, 14, 0, 0));
  });
 }

 /** Rename, add entries, or ungroup. Ungroup only takes the name; every entry stays where it was. */
 static void menu(MainActivity a, final long id) {
  Store.Grp g = a.db.group(id);
  if (g == null) return;
  /* Ungroup comes first because it is the one that keeps everything. Deleting the entries is here too, behind
    the same confirm the rest of the app uses, and its Undo brings them back into the group. */
  Sheets.pick(a, g.name, Arrays.asList(L.t("Ungroup"), L.t("Rename"), L.t("Add entries"), L.t("Delete entries")), Arrays.asList("other", "edit", "plus", "trash"), 0, i -> {
   if (i == 0) ungroupConfirm(a, id);
   else if (i == 1) Sheets.form(a, "Rename group", new String[]{"Group name"}, new String[]{g.name}, new int[]{Sheets.TEXT}, "Save", v -> {
    if (!v[0].trim().isEmpty()) { a.db.renameGroup(id, v[0].trim()); a.refresh(); }
   }, null);
   else if (i == 2) addEntries(a, id);
   else deleteEntries(a, id);
  });
 }

 static void ungroupConfirm(MainActivity a, final long id) {
  Sheets.confirm(a, "Ungroup this group?", "The name goes. Every entry stays in the ledger, exactly as it is.", "Ungroup", () -> {
   a.db.ungroup(id); a.closeAll(); a.refresh(); a.toast(L.t("Group removed"), null);
  });
 }

 /** The other action: the group's entries go to the Trash together, where they can be brought back for thirty
  *  days. Trashing keeps the group on each entry, so Undo brings them back into the group. */
 static void deleteEntries(MainActivity a, final long id) {
  final List<Store.Tx> rows = a.db.groupTxs(id);
  if (rows.isEmpty()) { a.toast(L.t("Nothing in this group yet"), null); return; }
  final List<Long> ids = new ArrayList<>();
  for (Store.Tx t : rows) ids.add(t.id);
  Sheets.confirm(a, L.t("Delete these entries?"), ids.size() + " " + L.t("entries go to the Trash, where they can be brought back for thirty days."), L.t("Delete"), () -> {
   a.db.trashMany(ids, n -> { });
   a.closeAll(); a.refresh();
   a.toast(ids.size() + " " + L.t("entries moved to the bin"), () -> { for (Long t : ids) a.db.restoreTx(t); a.refresh(); });
  });
 }

 /** Picks one ledger entry that is not in a group yet and puts it in this one. */
 static void addEntries(MainActivity a, final long id) {
  final List<Store.Tx> free = new ArrayList<>();
  for (Store.Tx t : a.db.recent(400)) if (t.grp == 0) free.add(t);
  if (free.isEmpty()) { a.toast(L.t("Nothing left to add"), null); return; }
  List<String> labels = new ArrayList<>(), icons = new ArrayList<>();
  for (Store.Tx t : free) {
   labels.add(Fmt.shortDate(t.day) + "   " + (t.note.isEmpty() ? Kit.kindName(t.kind) : t.note) + "   " + Fmt.money(t.amount));
   icons.add("plus");
  }
  Sheets.pick(a, "Add entries", labels, icons, -1, i -> { a.db.setGroup(free.get(i).id, id); a.refresh(); });
 }

 /** Long press an entry on the group page to take it out of the group. The entry itself is untouched. */
 static void removeMenu(MainActivity a, final long id, final Store.Tx t) {
  Sheets.pick(a, t.note.isEmpty() ? Kit.kindName(t.kind) : t.note, Arrays.asList(L.t("Remove from this group")), null, -1, i -> {
   a.db.setGroup(t.id, 0); a.refresh();
  });
 }
}
