/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.text.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;

final class LedgerPage {
 private LedgerPage() {}
 static final String[][] FILTERS = {{"all", "All"}, {"expense", "Spent"}, {"income", "Income"}, {"transfer", "Moves"}, {"people", "People"}};

 static boolean match(String filter, Store.Tx t) {
  switch (filter) { case "all": return true; case "people": return t.kind.equals("lent") || t.kind.equals("borrowed") || t.kind.startsWith("repay"); default: return t.kind.equals(filter); }
 }

 /** Swipe left on the month for the newer month, swipe right for the older one. The arrow buttons still work. */
 /** Moves the ledger one month (+1 next, -1 previous) and slides the new month in from the side. Plain jump when animations are off. */
 static void goMonth(MainActivity a, int dir) {
  a.ledgerMonth = a.ledgerMonth.plusMonths(dir); a.ledgerDay = 0; a.refresh();
  if (a.tabHost.getChildCount() == 0) return;
  final View v = a.tabHost.getChildAt(0);
  if (!Ui.motion(v)) return;
  v.setTranslationX(dir * Ui.dp(72)); v.setAlpha(0.35f);
  v.animate().translationX(0).alpha(1f).setDuration(200).start();
 }

 static void swipeMonth(MainActivity a, View v, Runnable newer, Runnable older) {
  final float[] d = {0, 0}; final boolean[] drag = {false}; final int slop = android.view.ViewConfiguration.get(a).getScaledTouchSlop();
  v.setOnTouchListener((vv, e) -> {
   int ac = e.getActionMasked();
   if (ac == android.view.MotionEvent.ACTION_DOWN) { d[0] = e.getX(); d[1] = e.getY(); drag[0] = false; return true; }
   float dx = e.getX() - d[0], dy = e.getY() - d[1];
   if (ac == android.view.MotionEvent.ACTION_MOVE) {
    if (!drag[0] && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.3f) { drag[0] = true; if (vv.getParent() != null) vv.getParent().requestDisallowInterceptTouchEvent(true); }
    return true;
   }
   if (ac == android.view.MotionEvent.ACTION_UP && drag[0]) {
    if (dx < -Ui.dp(48)) { Ui.buzzTick(vv); newer.run(); } else if (dx > Ui.dp(48)) { Ui.buzzTick(vv); older.run(); }
   }
   return true;
  });
 }

 static View build(MainActivity a) {
  Store db = a.db; ScrollView[] sv = new ScrollView[1]; LinearLayout c = Kit.column(a, sv, true);
  c.addView(Kit.title(a, "Everything you have noted", "Ledger", true));
  YearMonth ym = a.ledgerMonth;
  LinearLayout nav = Ui.row(a); nav.setBackground(Ui.shape(Ui.surface, 26)); nav.setPadding(Ui.dp(8), Ui.dp(8), Ui.dp(8), Ui.dp(8));
  FrameLayout l = Ui.badge(a, "left", 44, Ui.surface2, Ui.ink), r = Ui.badge(a, "right", 44, Ui.surface2, Ui.ink); l.setContentDescription(L.t("Previous month")); r.setContentDescription(L.t("Next month"));
  nav.addView(l, Ui.lp(Ui.dp(44), Ui.dp(44))); TextView mt = Ui.big(a, Fmt.month(ym), 18, Ui.ink); mt.setGravity(Gravity.CENTER); nav.addView(mt, Ui.weight(1)); nav.addView(r, Ui.lp(Ui.dp(44), Ui.dp(44)));
  Ui.tap(l, () -> goMonth(a, -1)); Ui.tap(r, () -> goMonth(a, 1)); c.addView(nav);
  swipeMonth(a, mt, () -> goMonth(a, 1), () -> goMonth(a, -1));
  if (sv[0] instanceof SwipeScroll) ((SwipeScroll) sv[0]).onSwipe = dir -> { Ui.buzzTick(sv[0]); goMonth(a, dir); };

  boolean ranged = !a.ledgerFrom.isEmpty() || !a.ledgerTo.isEmpty();
  String lf = ranged ? (a.ledgerFrom.isEmpty() ? "0000-01-01" : a.ledgerFrom) : Fmt.from(ym), lt = ranged ? (a.ledgerTo.isEmpty() ? "9999-12-31" : a.ledgerTo) : Fmt.to(ym);
  long in = db.sumKind("income", lf, lt), out = db.expenseSum(lf, lt); Map<Integer, Long> spend = a.ledgerCalendar ? db.spendByDay(lf, lt) : new HashMap<>();
  LinearLayout sum = Ui.row(a); sum.setPadding(Ui.dp(4), Ui.dp(16), Ui.dp(4), Ui.dp(4));
  sum.addView(kv(a, "Income", Fmt.money(in), Ui.pos), Ui.weight(1)); sum.addView(kv(a, "Spent", Fmt.money(out), Ui.ink), Ui.weight(1)); sum.addView(kv(a, "Net", Fmt.money(in - out), in - out < 0 ? Ui.neg : Ui.ink), Ui.weight(1)); c.addView(sum);

  // search + calendar toggle
  LinearLayout sr = Ui.row(a);
  LiveSearch ls = new LiveSearch(a, "Search entries...", a.ledgerQuery, q -> { a.ledgerQuery = q; a.tabHost.removeAllViews(); View v = LedgerPage.build(a); a.tabHost.addView(v); EditText ne = v.findViewWithTag("q"); if (ne != null) { ne.requestFocus(); ne.setSelection(ne.getText().length()); } });
  ls.startOpen();
  sr.addView(ls, Ui.weight(1));
  FrameLayout cal = Ui.badge(a, "calendar", 44, a.ledgerCalendar ? Ui.accent : Ui.surface2, a.ledgerCalendar ? Ui.onAccent : Ui.ink); sr.addView(cal, Ui.lp(Ui.dp(44), Ui.dp(44))); cal.setContentDescription(L.t("Calendar view")); Ui.tap(cal, () -> { a.ledgerCalendar = !a.ledgerCalendar; a.refresh(); });
  FrameLayout fb = Ui.badge(a, "filter", 44, filtersOn(a) ? Ui.accent : Ui.surface2, filtersOn(a) ? Ui.onAccent : Ui.ink); sr.addView(fb, Ui.lp(Ui.dp(44), Ui.dp(44))); fb.setContentDescription(L.t("More filters")); fb.setTag("filterBtn"); Ui.tap(fb, () -> filterSheet(a));
  c.addView(sr, Ui.lpm(-1, -2, 0, 14, 0, 0));
  /* A search that matches a group name finds the group itself, not only its entries. */
  String qq = a.ledgerQuery.trim().toLowerCase(Locale.ROOT);
  if (!qq.isEmpty()) {
   List<Store.Grp> hits = new ArrayList<>();
   for (Store.Grp g : db.groups()) if (g.name.toLowerCase(Locale.ROOT).contains(qq)) hits.add(g);
   if (!hits.isEmpty()) {
    LinearLayout card = Ui.card(a); card.setTag("groupHits");
    for (int i = 0; i < hits.size(); i++) {
     final Store.Grp g = hits.get(i);
     if (i > 0) card.addView(Ui.divider(a));
     LinearLayout hit = Ui.row(a); hit.setGravity(Gravity.CENTER_VERTICAL); hit.setPadding(0, Ui.dp(12), 0, Ui.dp(12));
     hit.addView(Groups.dot(a, g.colour), Ui.lpm(Ui.dp(26), Ui.dp(26), 0, 0, 14, 0));
     LinearLayout hm = Ui.col(a);
     hm.addView(Ui.text(a, g.name, 15, Ui.ink, true));
     hm.addView(Ui.text(a, db.groupCount(g.id) + " " + L.t("entries in this group"), 12.5f, Ui.muted, false));
     hit.addView(hm, Ui.weight(1));
     hit.addView(Ui.icon(a, "right", 18, Ui.muted));
     hit.setTag("groupHit" + g.id);
     Ui.tap(hit, () -> Groups.open(a, g.id));
     card.addView(hit);
    }
    c.addView(card, Ui.lpm(-1, -2, 0, 14, 0, 0));
   }
  }
  HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); LinearLayout pr = Ui.row(a); pr.setPadding(0, Ui.dp(12), 0, 0);
  for (String[] f : FILTERS) { TextView p = Ui.pill(a, f[1], a.ledgerFilter.equals(f[0])); pr.addView(p, Ui.lpm(-2, -2, 0, 0, 8, 0)); Ui.tap(p, () -> { a.ledgerFilter = f[0]; a.refresh(); }); }
  hs.addView(pr); c.addView(hs);

  if (a.ledgerCalendar) { LinearLayout cc = Ui.card(a); Charts.Heat h = new Charts.Heat(a, ym, spend, a.ledgerDay, d -> { a.ledgerDay = a.ledgerDay == d ? 0 : d; a.refresh(); }); cc.addView(h, new LinearLayout.LayoutParams(-1, -2)); cc.addView(Ui.text(a, a.ledgerDay > 0 ? "Showing day " + a.ledgerDay + ". Tap it again to clear." : (Ui.dark ? "Brighter days are where you spent more. Tap a day." : "Darker days are where you spent more. Tap a day."), 12, Ui.muted, false), Ui.lpm(-2, -2, 0, 10, 0, 0)); c.addView(cc, Ui.lpm(-1, -2, 0, 14, 0, 0)); }

  Map<Long, Store.Cat> cats = db.categoryMap(); Map<Long, Store.Acc> accs = Kit.accMap(db); Map<Long, Store.Person> people = Kit.peopleMap(db);
  String q = a.ledgerQuery.trim().toLowerCase(Locale.ROOT); long amt = amountQuery(q); syncPaging(a, q);
  Store.Filter flt = filter(a, q, amt, cats, people, lf, lt); long total = db.count(flt); List<Store.Tx> shown = db.page(flt, a.ledgerShow);

  if (total == 0) { LinearLayout em = Ui.card(a); em.addView(Kit.empty(a, "search", "No entries here", q.isEmpty() ? "Nothing in this month for this filter." : "Nothing matches your search.", "Add an entry", () -> a.openEntry(Store.KINDS[0], null))); c.addView(em, Ui.lpm(-1, -2, 0, 16, 0, 0)); }
  addRows(a, c, shown, total, db.dayExpense(flt, shown), cats, accs, people);
  return sv[0];
 }
 static final int PAGE = 150;

 /** Adds the entry rows, one page at a time, so a month with thousands of rows opens quickly. */
 static void addRows(MainActivity a, LinearLayout c, List<Store.Tx> shown, long total, Map<String, Long> dayOut, Map<Long, Store.Cat> cats, Map<Long, Store.Acc> accs, Map<Long, Store.Person> people) {
  String day = ""; LinearLayout card = null; int n = 0;
  for (Store.Tx t : shown) {
   if (!t.day.equals(day)) {
    day = t.day; long out = dayOut.getOrDefault(day, 0L);
    LinearLayout hd = Ui.row(a); hd.setPadding(Ui.dp(4), Ui.dp(22), Ui.dp(4), Ui.dp(10));
    hd.addView(Ui.text(a, Fmt.dayLabel(t.day), 14, Ui.ink, true), Ui.weight(1));
    if (out > 0) hd.addView(Ui.text(a, "-" + Fmt.money(out), 13, Ui.muted, true));
    c.addView(hd);
    card = Ui.card(a); card.setPadding(Ui.dp(16), Ui.dp(4), Ui.dp(16), Ui.dp(4)); c.addView(card);
   } else card.addView(Ui.divider(a));
   View row = Kit.txRow(a, t, cats, accs, people, false, a.sel.contains(t.id), () -> { if (a.selecting()) a.toggleSelect(t.id); else a.openTx(t); });
   row.setOnLongClickListener(v -> { a.select(t.id); Ui.buzzTick(v); return true; });
   card.addView(row);
  }
  if (total > shown.size()) addMore(a, c, total);
 }

 static void addMore(MainActivity a, LinearLayout c, long total) {
  c.addView(Ui.text(a, "Showing " + a.ledgerShow + " of " + total, 13, Ui.muted, false), Ui.lpm(-1, -2, 4, 16, 0, 0));
  TextView more = Ui.button(a, "Show more entries", false); c.addView(more, Ui.lpm(-1, -2, 0, 8, 0, 0));
  Ui.tap(more, () -> { a.ledgerShow += PAGE; a.refresh(); });
 }
 /** Starts again at one page when the month, filter or search changes. */
 static void syncPaging(MainActivity a, String q) {
  String key = a.ledgerMonth + "|" + a.ledgerFilter + "|" + a.ledgerCat + "|" + a.ledgerGrp + "|" + a.ledgerMin + "|" + a.ledgerMax + "|" + a.ledgerDay + "|" + q + "|" + a.ledgerFrom + "|" + a.ledgerTo;
  if (!key.equals(a.ledgerKey)) { a.ledgerKey = key; a.ledgerShow = PAGE; }
 }

 static final String[] ALL_KINDS = {"expense", "income", "transfer", "lent", "borrowed", "repay_in", "repay_out"};

 /** The month or range, the pill, category, amount and day filters, and the search, as one database query. */
 static Store.Filter filter(MainActivity a, String q, long amt, Map<Long, Store.Cat> cats, Map<Long, Store.Person> people, String from, String to) {
  Store.Filter f = new Store.Filter().and("day>=? AND day<=?", from, to);
  switch (a.ledgerFilter) {
   case "all": break;
   case "people": f.and("(kind IN ('lent','borrowed') OR kind LIKE 'repay%')"); break;
   default: f.and("kind=?", a.ledgerFilter);
  }
  if (a.ledgerCat != 0) f.and("cat=?", "" + a.ledgerCat);
  if (a.ledgerGrp != 0) f.and("grp=?", "" + a.ledgerGrp);
  if (a.ledgerMin > 0) f.and("amount>=?", "" + a.ledgerMin);
  if (a.ledgerMax > 0) f.and("amount<=?", "" + a.ledgerMax);
  if (a.ledgerDay > 0) f.and("CAST(substr(day,9,2) AS INTEGER)=?", "" + a.ledgerDay);
  if (!q.isEmpty()) searchClause(f, q, amt, cats, people);
  return f;
 }

 private static void searchClause(Store.Filter f, String q, long amt, Map<Long, Store.Cat> cats, Map<Long, Store.Person> people) {
  List<String> parts = new ArrayList<>(); List<String> args = new ArrayList<>();
  parts.add("instr(lower(note || ' ' || tags), ?) > 0"); args.add(q);
  parts.add("grp IN (SELECT id FROM grp WHERE instr(lower(name), ?) > 0)"); args.add(q);
  String catIds = ids(cats.values(), q, c -> c.name, c -> c.id); if (!catIds.isEmpty()) parts.add("cat IN (" + catIds + ")");
  String personIds = ids(people.values(), q, p -> p.name, p -> p.id); if (!personIds.isEmpty()) parts.add("person IN (" + personIds + ")");
  StringBuilder kinds = new StringBuilder();
  for (String k : ALL_KINDS) if (Kit.kindName(k).toLowerCase(Locale.ROOT).contains(q)) kinds.append(kinds.length() == 0 ? "" : ",").append("'").append(k).append("'");
  if (kinds.length() > 0) parts.add("kind IN (" + kinds + ")");
  if (amt >= 0) { parts.add("amount=?"); args.add("" + amt); }
  f.and("(" + String.join(" OR ", parts) + ")", args.toArray(new String[0]));
 }

 private static <T> String ids(Collection<T> items, String q, java.util.function.Function<T, String> name, java.util.function.Function<T, Long> id) {
  StringBuilder b = new StringBuilder();
  for (T x : items) if (name.apply(x) != null && name.apply(x).toLowerCase(Locale.ROOT).contains(q)) b.append(b.length() == 0 ? "" : ",").append(id.apply(x));
  return b.toString();
 }
 /** A plain amount typed in search, in minor units; -1 when the query is not a plain amount. */
 static long amountQuery(String q) {
  String x = q.replace("\u20B9", "").replace(",", "").replace(" ", "").trim();
  if (!x.matches("\\d+(\\.\\d{1,2})?") || x.length() > 15) return -1;
  try { return Math.round(Double.parseDouble(x) * 100); } catch (Exception e) { return -1; }
 }

 static boolean filtersOn(MainActivity a) { return a.ledgerCat != 0 || a.ledgerGrp != 0 || a.ledgerMin > 0 || a.ledgerMax > 0 || !a.ledgerFrom.isEmpty() || !a.ledgerTo.isEmpty(); }

 static void filterSheet(MainActivity a) {
  LinearLayout c = Sheets.sheetBody(a, "Filter entries");
  Map<Long, Store.Cat> cats = a.db.categoryMap();
  TextView cat = Ui.button(a, a.ledgerCat == 0 ? "Any category" : (cats.get(a.ledgerCat) == null ? "Any category" : cats.get(a.ledgerCat).name), false); c.addView(cat, Ui.lpm(-1, -2, 0, 8, 0, 0));
  Ui.tap(cat, () -> {
   List<Store.Cat> all = a.db.categories(null); List<String> labels = new ArrayList<>(), icons = new ArrayList<>();
   labels.add("Any category"); icons.add("other");
   for (Store.Cat x : all) { labels.add(x.name); icons.add(x.icon); }
   int sel = 0; for (int i = 0; i < all.size(); i++) if (all.get(i).id == a.ledgerCat) sel = i + 1;
   Sheets.pick(a, "Category", labels, icons, sel, i -> { a.ledgerCat = i == 0 ? 0 : all.get(i - 1).id; a.swap(() -> filterSheet(a)); });
  });
  final List<Store.Grp> gs = a.db.groups();
  String gname = "Any group";
  for (Store.Grp g : gs) if (g.id == a.ledgerGrp) gname = g.name;
  TextView grpBtn = Ui.button(a, gname, false); grpBtn.setTag("filterGroup"); c.addView(grpBtn, Ui.lpm(-1, -2, 0, 8, 0, 0));
  Ui.tap(grpBtn, () -> {
   List<String> labels = new ArrayList<>(), icons = new ArrayList<>();
   labels.add("Any group"); icons.add("other");
   int sel = 0;
   for (int i = 0; i < gs.size(); i++) { labels.add(gs.get(i).name); icons.add("people"); if (gs.get(i).id == a.ledgerGrp) sel = i + 1; }
   Sheets.pick(a, "Group", labels, icons, sel, i -> { a.ledgerGrp = i == 0 ? 0 : gs.get(i - 1).id; a.swap(() -> filterSheet(a)); });
  });
  TextView from = Ui.button(a, a.ledgerFrom.isEmpty() ? "From any date" : "From " + a.ledgerFrom, false); c.addView(from, Ui.lpm(-1, -2, 0, 8, 0, 0));
  Ui.tap(from, () -> DateSheet.show(a, Fmt.dateOr(a.ledgerFrom, LocalDate.now()), d -> { a.ledgerFrom = d.toString(); a.swap(() -> filterSheet(a)); }));
  TextView to = Ui.button(a, a.ledgerTo.isEmpty() ? "To any date" : "To " + a.ledgerTo, false); c.addView(to, Ui.lpm(-1, -2, 0, 8, 0, 0));
  Ui.tap(to, () -> DateSheet.show(a, Fmt.dateOr(a.ledgerTo, LocalDate.now()), d -> { a.ledgerTo = d.toString(); a.swap(() -> filterSheet(a)); }));
  EditText min = Sheets.field(a, "At least (amount, optional)", a.ledgerMin > 0 ? "" + (a.ledgerMin / 100.0) : "", Sheets.NUMBER); c.addView(min, Ui.lpm(-1, -2, 0, 8, 0, 0));
  EditText max = Sheets.field(a, "At most (amount, optional)", a.ledgerMax > 0 ? "" + (a.ledgerMax / 100.0) : "", Sheets.NUMBER); c.addView(max, Ui.lpm(-1, -2, 0, 8, 0, 0));
  TextView apply = Ui.button(a, "Apply", true); c.addView(apply, Ui.lpm(-1, -2, 0, 12, 0, 0));
  Ui.tap(apply, () -> {
   a.ledgerMin = Ledger.parse(min.getText().toString().trim()); if (a.ledgerMin < 0) a.ledgerMin = 0;
   a.ledgerMax = Ledger.parse(max.getText().toString().trim()); if (a.ledgerMax < 0) a.ledgerMax = 0;
   a.closeAll(); a.refresh();
  });
  TextView clear = Ui.button(a, "Clear all filters", false); c.addView(clear, Ui.lpm(-1, -2, 0, 8, 0, 0));
  Ui.tap(clear, () -> { a.ledgerCat = 0; a.ledgerGrp = 0; a.ledgerMin = 0; a.ledgerMax = 0; a.ledgerFrom = ""; a.ledgerTo = ""; a.closeAll(); a.refresh(); });
  Sheets.show(a, c);
 }

 static View kv(MainActivity a, String k, String v, int color) { LinearLayout l = Ui.col(a); l.addView(Ui.text(a, k, 12, Ui.muted, true)); TextView t = Ui.big(a, v, 18, color); t.setPadding(0, Ui.dp(5), 0, 0); l.addView(t); return l; }
}
