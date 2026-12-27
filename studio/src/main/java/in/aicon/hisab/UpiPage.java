/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Intent;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import java.util.*;

/** Settings for reading UPI payment alerts. Everything here is optional and off until switched on. */
final class UpiPage {
 private UpiPage() {}

 private static void flagRow(MainActivity a, LinearLayout c, String label, String key, boolean def, Runnable after) {
  Switch s = Ui.toggle(a); s.setText(L.t(label)); s.setTextColor(Ui.ink); s.setTag(key); s.setChecked(a.db.flag(key, def));
  s.setOnCheckedChangeListener((v, on) -> { a.db.setPref(key, on ? "1" : "0"); UpiNotif.syncGate(a, a.db); if (after != null) after.run(); });
  c.addView(s, Ui.lpm(-1, -2, 0, 12, 0, 0));
 }
 private static LinearLayout card(MainActivity a) { LinearLayout k = Ui.card(a); k.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(6)); return k; }
 private static void line(LinearLayout card) { if (card.getChildCount() > 0) card.addView(Ui.divider(card.getContext())); }
 private static String accName(MainActivity a, String key) { try { Store.Acc x = a.db.account(Long.parseLong(a.db.pref(key, "0"))); return x == null ? "" : x.name; } catch (Exception e) { return ""; } }
 private static String modeName(String m) { return m.equals("ask") ? "Ask me first" : m.equals("auto") ? "Add it for me" : "Same as main setting"; }
 static String rupees(long paise) { return paise == 0 ? "No minimum" : "₹" + Fmt.num(paise); }

 /** Pick one account and store its id under key. */
 static void pickAccount(MainActivity a, String key, boolean allowNone, Runnable done) {
  List<Store.Acc> accs = a.db.accounts(); List<String> names = new ArrayList<>(), icons = new ArrayList<>();
  if (allowNone) { names.add(L.t("Same as main setting")); icons.add("other"); }
  for (Store.Acc x : accs) { names.add(x.name); icons.add("bank"); }
  Sheets.pick(a, "Add UPI entries to", names, icons, -1, i -> {
   if (allowNone && i == 0) a.db.getWritableDatabase().delete("prefs", "k=?", new String[]{key});
   else a.db.setPref(key, "" + accs.get(allowNone ? i - 1 : i).id);
   a.refresh(); if (done != null) done.run();
  });
 }
 static void pickMode(MainActivity a, String key, boolean allowSame) {
  List<String> l = new ArrayList<>(Arrays.asList("Add it for me", "Ask me first")); if (allowSame) l.add(0, "Same as main setting");
  Sheets.pick(a, "When a payment is found", l, null, -1, i -> {
   String v = l.get(i);
   if (v.equals("Same as main setting")) a.db.getWritableDatabase().delete("prefs", "k=?", new String[]{key}); else a.db.setPref(key, v.equals("Ask me first") ? "ask" : "auto");
   a.refresh();
  });
 }
 static void pickCategory(MainActivity a, java.util.function.LongConsumer done, boolean allowNone, Runnable none) {
  List<Store.Cat> cats = a.db.categories("expense"); List<String> names = new ArrayList<>(), icons = new ArrayList<>();
  if (allowNone) { names.add(L.t("Same as main setting")); icons.add("other"); }
  for (Store.Cat k : cats) { names.add(k.name); icons.add(k.icon); }
  Sheets.pick(a, "Category", names, icons, -1, i -> { if (allowNone && i == 0) none.run(); else done.accept(cats.get(allowNone ? i - 1 : i).id); });
 }

 static void open(MainActivity a) {
  Kit.page(a, L.t("UPI payment alerts"), null, null, c -> {
   c.addView(Ui.text(a, "Hisab can read payment alerts from your UPI apps and add them as entries. This is off until you switch it on. Only the apps you allow are read. The alert text is read on this phone, used once to make the entry and then dropped. Nothing is stored except the entry, and nothing is sent anywhere.", 13.5f, Ui.muted, false));
   c.addView(Ui.text(a, "If a notification only says Protected message, your phone's app lock is hiding the amount, and Hisab cannot read it. Turn off hide notification content for your bank app, or use bank SMS. Banks send an SMS to the payer. For money received, many send one only for larger credits, so small credits may need a manual entry.", 13, Ui.muted, false), Ui.lpm(-1, -2, 0, 10, 0, 0));
   boolean access = UpiNotif.accessOn(a);
   c.addView(Ui.text(a, access ? "Android notification access: on" : "Android notification access: off", 13, access ? Ui.ink : Ui.neg, true), Ui.lpm(-1, -2, 0, 10, 0, 0));
   Switch main = Ui.toggle(a); main.setText(L.t("Read UPI payment alerts")); main.setTextColor(Ui.ink); main.setTag("upiMain"); main.setChecked(a.db.flag("upiNotif", false));
   c.addView(main, Ui.lpm(-1, -2, 0, 14, 0, 0));
   main.setOnCheckedChangeListener((v, on) -> {
    if (!on) { a.db.setPref("upiNotif", "0"); UpiNotif.syncGate(a, a.db); a.refresh(); return; }
    v.setOnCheckedChangeListener(null); v.setChecked(false);
    if (accName(a, "upiAccount").isEmpty()) { a.toast("Choose an account first", null); return; }
    Sheets.confirm(a, "Allow notification access?", "Android will open its notification access page. Find Hisab and switch it on. Hisab reads only the apps you allow here and drops every other alert at once. You can switch it off in Android at any time.", "Continue", () -> {
     a.db.setPref("upiNotif", "1"); UpiNotif.syncGate(a, a.db);
     if (!UpiNotif.accessOn(a)) openAccess(a);
     a.refresh();
    });
   });
   LinearLayout k = card(a);
   String acc = accName(a, "upiAccount");
   k.addView(Settings.item(a, "bank", "Add entries to", acc.isEmpty() ? L.t("Choose an account") : acc, () -> pickAccount(a, "upiAccount", false, null)));
   line(k); k.addView(Settings.item(a, "check", "When a payment is found", modeName(a.db.pref("upiMode", "auto")), () -> pickMode(a, "upiMode", false)));
   c.addView(k, Ui.lpm(-1, -2, 0, 14, 0, 0));
   flagRow(a, c, "Add payments I make as expenses", "upiDebit", true, null);
   flagRow(a, c, "Also add money received as income", "upiCredit", false, null);
   flagRow(a, c, "Show a notice when an entry is added", "upiNotify", false, null);
   flagRow(a, c, "Keep a short log of what was read", "upiLog", false, null);
   c.addView(Ui.text(a, "The log keeps the amount, the name and the result. It never keeps the words of the alert.", 12, Ui.muted, false), Ui.lpm(-1, -2, 0, 2, 0, 0));
   flagRow(a, c, "Read any app that shows a UPI payment", "upiGeneric", false, () -> a.refresh());
   c.addView(Ui.text(a, "With this on, Hisab looks at the text of every alert on this phone, in memory only, to find UPI payments. Alerts that are not UPI payments are dropped at once. Messaging and email apps are skipped. Turn it off to read only the apps in the list.", 12, Ui.muted, false), Ui.lpm(-1, -2, 0, 2, 0, 0));
   LinearLayout nav = card(a);
   nav.addView(Settings.item(a, "phone", "Apps", UpiNotif.APPS.length + UpiNotif.custom(a.db).size() + "", () -> apps(a)));
   line(nav); nav.addView(Settings.item(a, "filter", "Rules", "Minimum, words, categories, formats", () -> rules(a)));
   int waiting = UpiNotif.pending(a.db).size();
   line(nav); nav.addView(Settings.item(a, "ledger", "Review", waiting > 0 ? waiting + " waiting" : "Waiting, log, added", () -> review(a)));
   c.addView(nav, Ui.lpm(-1, -2, 0, 18, 0, 0));
   TextView test = Ui.button(a, "Try a notification text", false); test.setTag("upiTry"); c.addView(test, Ui.lpm(-1, -2, 0, 16, 0, 0));
   Ui.tap(test, () -> tryText(a));
   TextView clear = Ui.button(a, "Clear UPI alert data", false); c.addView(clear, Ui.lpm(-1, -2, 0, 10, 0, 0));
   Ui.tap(clear, () -> Sheets.confirm(a, "Clear UPI alert data?", "This removes the log, the waiting list and the list of added entries kept here. Entries already in your ledger stay.", "Clear", () -> { UpiNotif.clearAll(a.db); a.refresh(); }));
   c.addView(Ui.text(a, "Alert wording differs by app and version. The formats here are written from examples and are not checked on every phone. If an alert is missed, add the entry by hand. Entries from alerts go only to the account you chose.", 12, Ui.muted, false), Ui.lpm(-1, -2, 0, 14, 0, 0));
  });
 }

 static void openAccess(MainActivity a) {
  try { a.startActivity(new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
  catch (Exception e) { a.toast("Notification access page not found. Open Android Settings and look for Notification access", null); }
  if (android.os.Build.VERSION.SDK_INT >= 33) a.toast("If Hisab is greyed out, open App info, tap the three dots and allow restricted settings", null);
 }

 // ---- apps ----

 static void apps(MainActivity a) {
  Kit.page(a, "Apps", null, null, c -> {
   c.addView(Ui.text(a, "Tap an app to change how it is read. The package names are written from memory and may not match every phone. If an app is missing, add it by package name.", 13, Ui.muted, false));
   LinearLayout k = card(a);
   for (String[] app : UpiNotif.APPS) { line(k); k.addView(appRow(a, app[0], app[1])); }
   c.addView(k, Ui.lpm(-1, -2, 0, 12, 0, 0));
   List<String> own = UpiNotif.custom(a.db);
   if (!own.isEmpty()) {
    c.addView(Kit.sectionHead(a, "Apps you added", null, null));
    LinearLayout ck = card(a);
    for (String p : own) { line(ck); ck.addView(appRow(a, p, p)); }
    c.addView(ck);
   }
   TextView add = Ui.button(a, "Add an app by package name", true); add.setTag("upiAddApp"); c.addView(add, Ui.lpm(-1, -2, 0, 16, 0, 0));
   Ui.tap(add, () -> Sheets.form(a, "Add an app", new String[]{"Package name (like com.example.pay)"}, new String[]{""}, new int[]{android.text.InputType.TYPE_CLASS_TEXT}, "Add", v -> {
    String p = v[0].trim();
    if (!UpiNotif.validPackage(p)) { a.toast("That is not a valid package name", null); return; }
    a.db.setPref("upiCustom:" + p, "1"); UpiNotif.syncGate(a, a.db); a.refresh();
   }, null));
  });
 }
 private static android.view.View appRow(MainActivity a, String pkg, String name) {
  boolean on = UpiNotif.appOn(a.db, pkg);
  String sub = (on ? L.t("On") : L.t("Off")) + " · " + L.t(modeName(a.db.pref("upiMode:" + pkg, "")));
  android.view.View r = Settings.item(a, "phone", name, sub, () -> appSheet(a, pkg, name)); r.setTag("app:" + pkg); return r;
 }
 static void appSheet(MainActivity a, String pkg, String name) {
  boolean on = UpiNotif.appOn(a.db, pkg), mine = !UpiNotif.known(pkg);
  List<String> l = new ArrayList<>(Arrays.asList(on ? "Turn this app off" : "Turn this app on", "When a payment is found", "Add entries to", "Category"));
  if (mine) l.add("Remove this app");
  Sheets.pick(a, name, l, null, -1, i -> {
   if (i == 0) { a.db.setPref("upiApp:" + pkg, on ? "0" : "1"); UpiNotif.syncGate(a, a.db); a.refresh(); }
   else if (i == 1) pickMode(a, "upiMode:" + pkg, true);
   else if (i == 2) pickAccount(a, "upiAcc:" + pkg, true, null);
   else if (i == 3) pickCategory(a, id -> { a.db.setPref("upiCat:" + pkg, "" + id); a.refresh(); }, true, () -> { a.db.getWritableDatabase().delete("prefs", "k=?", new String[]{"upiCat:" + pkg}); a.refresh(); });
   else Sheets.confirm(a, "Remove this app?", "Hisab will stop reading it.", "Remove", () -> { a.db.getWritableDatabase().delete("prefs", "k IN (?,?,?,?,?)", new String[]{"upiCustom:" + pkg, "upiApp:" + pkg, "upiMode:" + pkg, "upiAcc:" + pkg, "upiCat:" + pkg}); UpiNotif.syncGate(a, a.db); a.refresh(); });
  });
 }

 // ---- rules ----

 static void rules(MainActivity a) {
  Kit.page(a, "Rules", null, null, c -> {
   LinearLayout k = card(a);
   k.addView(Settings.item(a, "coin", "Smallest amount to add", L.t(rupees(UpiNotif.minAmount(a.db))), () -> Sheets.form(a, "Smallest amount to add", new String[]{"Amount in rupees, 0 for none"}, new String[]{UpiNotif.minAmount(a.db) == 0 ? "" : Fmt.num(UpiNotif.minAmount(a.db)).replace(",", "")}, new int[]{Sheets.NUMBER}, "Save", v -> {
    try { a.db.setPref("upiMin", "" + new java.math.BigDecimal(v[0].trim().isEmpty() ? "0" : v[0].trim()).movePointRight(2).longValueExact()); } catch (Exception e) { a.toast("Enter a number", null); return; }
    a.refresh();
   }, null)));
   line(k); String words = a.db.pref("upiIgnore", "");
   k.addView(Settings.item(a, "filter", "Words to ignore", words.isEmpty() ? L.t("None") : words, () -> Sheets.form(a, "Words to ignore", new String[]{"Words, separated by commas"}, new String[]{words}, new int[]{android.text.InputType.TYPE_CLASS_TEXT}, "Save", v -> { a.db.setPref("upiIgnore", v[0].trim()); a.refresh(); }, null)));
   line(k); int w = UpiNotif.window(a.db);
   k.addView(Settings.item(a, "repeat", "Same payment in SMS and in the app", w == 0 ? L.t("Never join") : L.t(w + " min"), () -> Sheets.form(a, "Same payment in SMS and in the app", new String[]{"Minutes to treat as one payment, 0 to turn off"}, new String[]{"" + w}, new int[]{android.text.InputType.TYPE_CLASS_NUMBER}, "Save", v -> { try { a.db.setPref("upiWindow", "" + Math.max(0, Math.min(120, Integer.parseInt(v[0].trim())))); } catch (Exception e) { a.toast("Enter a number", null); return; } a.refresh(); }, null)));
   line(k); String from = a.db.pref("upiFrom", "-1"), to = a.db.pref("upiTo", "-1"); boolean hours = !from.equals("-1") && !to.equals("-1") && !from.equals(to);
   k.addView(Settings.item(a, "calendar", "Read only between", hours ? from + ":00 to " + to + ":00" : L.t("All day"), () -> Sheets.form(a, "Read only between", new String[]{"From hour (0 to 23)", "To hour (0 to 23). Leave both empty for all day"}, new String[]{hours ? from : "", hours ? to : ""}, new int[]{android.text.InputType.TYPE_CLASS_NUMBER, android.text.InputType.TYPE_CLASS_NUMBER}, "Save", v -> {
    try { if (v[0].trim().isEmpty() && v[1].trim().isEmpty()) { a.db.setPref("upiFrom", "-1"); a.db.setPref("upiTo", "-1"); } else { int f = Integer.parseInt(v[0].trim()), t = Integer.parseInt(v[1].trim()); if (f < 0 || f > 23 || t < 0 || t > 23) throw new NumberFormatException(); a.db.setPref("upiFrom", "" + f); a.db.setPref("upiTo", "" + t); } } catch (Exception e) { a.toast("Enter hours from 0 to 23", null); return; }
    a.refresh();
   }, null)));
   c.addView(k, Ui.lpm(-1, -2, 0, 4, 0, 0));
   LinearLayout g = Ui.col(a); flagRowIn(a, g, "Skip offers, codes and requests", "upiGuard", true); c.addView(g);
   c.addView(Kit.sectionHead(a, "Category rules", "Add", () -> addRule(a)));
   c.addView(Ui.text(a, "If the name has the word, the entry goes to that category.", 12.5f, Ui.muted, false));
   LinearLayout rk = card(a);
   try (android.database.Cursor q = a.db.getReadableDatabase().rawQuery("SELECT k,v FROM prefs WHERE k LIKE 'upiRule:%' ORDER BY k", null)) {
    while (q.moveToNext()) {
     final String kw = q.getString(0).substring(8); String cat = "?"; try { long id = Long.parseLong(q.getString(1)); for (Store.Cat x : a.db.categories("expense")) if (x.id == id) cat = x.name; } catch (Exception ignored) {}
     line(rk); android.view.View row = Settings.item(a, "tag", kw, cat, () -> Sheets.confirm(a, "Remove this rule?", kw, "Remove", () -> { a.db.getWritableDatabase().delete("prefs", "k=?", new String[]{"upiRule:" + kw}); a.refresh(); })); rk.addView(row);
    }
   }
   if (rk.getChildCount() > 0) c.addView(rk);
   c.addView(Kit.sectionHead(a, "Your own formats", "Add", () -> addFormat(a)));
   c.addView(Ui.text(a, "For an alert Hisab does not read, write it with {amount} and {who} in place of the number and the name. Example: Paid {amount} to {who}", 12.5f, Ui.muted, false));
   LinearLayout fk = card(a);
   try (android.database.Cursor q = a.db.getReadableDatabase().rawQuery("SELECT k,v FROM prefs WHERE k LIKE 'upiPat:%' ORDER BY k", null)) {
    while (q.moveToNext()) {
     final String key = q.getString(0); String[] p = q.getString(1).split("\t", 2); if (p.length < 2) continue;
     line(fk); fk.addView(Settings.item(a, "pen", p[1], p[0].equals("credit") ? L.t("Money received") : L.t("Payment made"), () -> Sheets.confirm(a, "Remove this format?", "", "Remove", () -> { a.db.getWritableDatabase().delete("prefs", "k=?", new String[]{key}); a.refresh(); })));
    }
   }
   if (fk.getChildCount() > 0) c.addView(fk);
  });
 }
 private static void flagRowIn(MainActivity a, LinearLayout c, String label, String key, boolean def) { flagRow(a, c, label, key, def, null); }
 static void addRule(MainActivity a) {
  Sheets.form(a, "New category rule", new String[]{"Word in the name"}, new String[]{""}, new int[]{android.text.InputType.TYPE_CLASS_TEXT}, "Next", v -> {
   String kw = v[0].trim().toLowerCase(Locale.ROOT); if (kw.isEmpty() || kw.length() > 30) { a.toast("Enter a word", null); return; }
   pickCategory(a, id -> { a.db.setPref("upiRule:" + kw, "" + id); a.refresh(); }, false, null);
  }, null);
 }
 static void addFormat(MainActivity a) {
  Sheets.form(a, "New format", new String[]{"Format, with {amount} and {who}"}, new String[]{"Paid {amount} to {who}"}, new int[]{android.text.InputType.TYPE_CLASS_TEXT}, "Next", v -> {
   String t = v[0].trim(); if (UpiNotif.template(t) == null) { a.toast("The format needs {amount}", null); return; }
   Sheets.pick(a, "This format is for", Arrays.asList("Payment made", "Money received"), null, -1, i -> { a.db.setPref("upiPat:" + String.format(Locale.ROOT, "%015d", System.currentTimeMillis()), (i == 1 ? "credit" : "debit") + "\t" + t); a.refresh(); });
  }, null);
 }

 // ---- review ----

 static void review(MainActivity a) {
  Kit.page(a, "Review", null, null, c -> {
   List<UpiNotif.Pend> waiting = UpiNotif.pending(a.db);
   c.addView(Kit.sectionHead(a, "Waiting for you", null, null));
   if (waiting.isEmpty()) c.addView(Ui.text(a, "Nothing is waiting.", 13.5f, Ui.muted, false));
   for (UpiNotif.Pend p : waiting) {
    LinearLayout card = Ui.card(a); card.setTag("pend");
    card.addView(Ui.text(a, (p.credit ? "+" : "-") + BankSms.inr(p.amount) + (p.who.isEmpty() ? "" : " · " + SmsTx.pretty(p.who)), 16, Ui.ink, true));
    card.addView(Ui.text(a, UpiNotif.label(p.pkg) + " · " + p.day, 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 4, 0, 0));
    LinearLayout row = Ui.row(a);
    TextView yes = Ui.button(a, "Add it", true), no = Ui.button(a, "Ignore", false); yes.setTag("pendYes"); no.setTag("pendNo");
    row.addView(yes, Ui.lpm(-2, -2, 0, 0, 10, 0)); row.addView(no);
    card.addView(row, Ui.lpm(-1, -2, 0, 12, 0, 0));
    Ui.tap(yes, () -> { if (!UpiNotif.confirm(a.db, p)) a.toast("That account is gone. Choose another account", null); a.refresh(); });
    Ui.tap(no, () -> { UpiNotif.discard(a.db, p); a.refresh(); });
    c.addView(card, Ui.lpm(-1, -2, 0, 10, 0, 0));
   }
   List<String[]> log = UpiNotif.logLines(a.db);
   if (a.db.flag("upiLog", false)) {
    c.addView(Kit.sectionHead(a, "What was read", null, null));
    if (log.isEmpty()) c.addView(Ui.text(a, "Nothing yet.", 13.5f, Ui.muted, false));
    LinearLayout lk = card(a);
    for (String[] e : log) {
     long at = 0; try { at = Long.parseLong(e[0]); } catch (Exception ignored) {}
     String when = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("dd MMM, HH:mm", L.locale()));
     String amt = e[3].equals("0") ? "" : (e[4].equals("c") ? "+" : "-") + BankSms.inr(Long.parseLong(e[3])) + (e[5].isEmpty() ? "" : " · " + SmsTx.pretty(e[5]));
     line(lk); LinearLayout r = Ui.col(a); r.setPadding(0, Ui.dp(10), 0, Ui.dp(10));
     r.addView(Ui.text(a, L.t(e[2]) + " · " + e[1], 14, Ui.ink, true));
     r.addView(Ui.text(a, (amt.isEmpty() ? "" : amt + " · ") + when, 12.5f, Ui.muted, false));
     lk.addView(r);
    }
    c.addView(lk);
   }
   List<Store.Tx> done = UpiNotif.imported(a.db);
   if (!done.isEmpty()) {
    c.addView(Kit.sectionHead(a, "Added from UPI alerts", null, null));
    LinearLayout dk = card(a);
    Map<Long, Store.Cat> cats = a.db.categoryMap(); Map<Long, Store.Acc> accs = Kit.accMap(a.db); Map<Long, Store.Person> pm = Kit.peopleMap(a.db);
    for (Store.Tx t : done.subList(0, Math.min(done.size(), 50))) { line(dk); dk.addView(Kit.txRow(a, t, cats, accs, pm, true)); }
    c.addView(dk);
   }
  });
 }

 // ---- try a text ----

 static void tryText(MainActivity a) {
  Sheets.form(a, "Try a notification text", new String[]{"Title", "Text"}, new String[]{"", "Paid ₹250 to Rahul Kumar"}, new int[]{android.text.InputType.TYPE_CLASS_TEXT, android.text.InputType.TYPE_CLASS_TEXT}, "Check", v -> a.toast(describe(a.db, v[0], v[1]), null), null);
 }
 /** What the reader would do with this text. Nothing is saved. */
 static String describe(Store db, String title, String text) {
  String all = title + "\n" + text;
  UpiNotif.Hit h = UpiNotif.readCustom(db, all);
  if (h == null) h = UpiNotif.parse(true, all, db.flag("upiGuard", true));
  if (h == null) return "Not read as a payment";
  String why = UpiNotif.ignored(db, h, all);
  if (why != null) return why;
  return (h.credit ? "Would add income of " : "Would add an expense of ") + BankSms.inr(h.t.amount) + (h.t.who.isEmpty() ? "" : " to " + SmsTx.pretty(h.t.who));
 }
}
