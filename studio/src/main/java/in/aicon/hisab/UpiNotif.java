/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.*;
import java.util.*;
import java.util.regex.*;

/**
 * Opt-in expense and income entries from UPI payment alerts, read on this phone only.
 * Off until the user switches it on. Only apps the user allows are read; every other alert is dropped before its text is looked at.
 * The alert text is never stored. What is kept is the entry, and optionally a short log line with the amount and the result, never the words of the alert.
 * Original code. The alert formats are written from examples and are not checked on every phone.
 */
final class UpiNotif {
 private UpiNotif() {}

 /** Known UPI apps by package name. These names are written from memory and are not checked on a phone; the generic reader and "add by package" cover the rest. */
 static final String[][] APPS = {
  {"com.google.android.apps.nbu.paisa.user", "Google Pay"}, {"com.phonepe.app", "PhonePe"}, {"net.one97.paytm", "Paytm"}, {"in.org.npci.upiapp", "BHIM"},
  {"in.amazon.mShop.android.shopping", "Amazon Pay"}, {"com.dreamplug.androidapp", "CRED"}, {"com.naviapp", "Navi"}, {"money.super.payments", "super.money"},
  {"com.mobikwik_new", "MobiKwik"}, {"com.freecharge.android", "Freecharge"}, {"com.myairtelapp", "Airtel Thanks"},
  {"com.sbi.lotusintouch", "SBI YONO"}, {"com.sbi.SBFreedom", "SBI YONO Lite"}, {"com.snapwork.hdfc", "HDFC Bank"}, {"com.enstage.wibmo.hdfc", "PayZapp"},
  {"com.csam.icici.bank.imobile", "ICICI iMobile"}, {"com.upi.axispay", "Axis Pay"}, {"com.axis.mobile", "Axis Mobile"}, {"com.msf.kbank.mobile", "Kotak"},
  {"com.idfcfirstbank.optimus", "IDFC FIRST"}, {"com.fedmobile", "FedMobile"}
 };
 /** Messaging and mail apps are never read by the generic reader. Bank SMS has its own switch. */
 static final Set<String> SKIP = new HashSet<>(Arrays.asList("com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging", "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "com.google.android.gm", "com.android.systemui", "com.android.chrome", "com.truecaller", "com.microsoft.office.outlook", "com.google.android.dialer", "android"));

 static final Pattern BAN = Pattern.compile("(?is).*\\b(OTP|ONE[ -]TIME|E-?MANDATE|MANDATE|AUTO-?PAY|WILL BE|UPCOMING|SCHEDULED|REMINDER|REQUEST(?:ED|S)?|COLLECT|FAILED|DECLINED|PENDING|EXPIRED|OFFERS?|CASHBACK|REWARDS?|SCRATCH|LOAN|CREDIT CARD|DUE|KYC|REFUND(?:ED)?|REVERS(?:AL|ED)|COUPON|VOUCHER|WIN)\\b.*");
 static final Pattern DEBIT = Pattern.compile("(?i)\\b(paid|sent|debited|payment of|transferred|spent|payment successful)\\b");
 static final Pattern CREDIT = Pattern.compile("(?i)\\b(received|credited|deposited)\\b");
 static final Pattern UPI_WORD = Pattern.compile("(?i)\\bUPI\\b|[A-Za-z0-9._-]{2,}@[A-Za-z]{2,}");
 static final Pattern TO = Pattern.compile("(?i)\\b(?:to|at|towards|favou?ring)\\s+([A-Za-z][A-Za-z0-9 .&'()-]{1,40})");
 static final Pattern FROM = Pattern.compile("(?i)\\bfrom\\s+([A-Za-z][A-Za-z0-9 .&'()-]{1,40})");
 static final String CUT = "(?i)\\s+(?:successful(?:ly)?|completed|done|using|is|was|has|for|with|on|ref|utr|upi|avl|available|bal|balance|info|via|from|not you|if not|thru|through)\\b.*";
 static final Set<String> NOT_A_NAME = new HashSet<>(Arrays.asList("your", "a/c", "account", "ac", "upi", "bank", "the", "you", "me", "self", "your account"));

 /** One reading of an alert. */
 static final class Hit { SmsTx.T t = new SmsTx.T(); boolean credit; }
 /** Outcome of handling one alert. */
 static final class Out { String result = ""; boolean added, pending; long amount; boolean credit; long account; }

 // ---- parsing ----

 static Hit parse(boolean known, String all) {
  if (all == null || all.length() > 3000) return null;
  return parse(known, all, true);
 }
 static Hit parse(boolean known, String all, boolean guard) {
  if (guard && BAN.matcher(all).matches()) return null;
  if (!known && !UPI_WORD.matcher(all).find()) return null;
  boolean d = DEBIT.matcher(all).find(), c = CREDIT.matcher(all).find();
  if (d == c) return null;
  String work = BankSms.BALANCE.matcher(all).replaceAll(" ");
  work = BankSms.BALANCE_AFTER.matcher(work).replaceAll(" ");
  Set<String> amounts = new LinkedHashSet<>();
  for (Matcher m = SmsTx.MONEY_BEFORE.matcher(work); m.find(); ) amounts.add(m.group(1));
  for (Matcher m = SmsTx.MONEY_AFTER.matcher(work); m.find(); ) amounts.add(m.group(1));
  if (amounts.size() != 1) return null;
  Hit h = new Hit(); h.credit = c;
  try { h.t.amount = BankSms.parseMoney(amounts.iterator().next(), null); } catch (Exception e) { return null; }
  if (h.t.amount <= 0) return null;
  Matcher um = SmsTx.UTR.matcher(all); if (um.find()) h.t.utr = um.group(1).toUpperCase(Locale.ROOT);
  Matcher nm = (c ? FROM : TO).matcher(work);
  String name = nm.find() ? clean(nm.group(1)) : "";
  if (name.isEmpty()) { Matcher vm = SmsTx.VPA.matcher(work); if (vm.find()) name = vm.group(1); }
  setWho(h.t, name);
  return h;
 }
 static String clean(String raw) {
  String name = raw.replaceAll(CUT, "").replaceAll(SmsTx.STOP, "").replaceAll("[^A-Za-z0-9 .&'()-]+$", "").trim().replaceAll("\\s+", " ");
  if (name.length() < 2 || name.length() > 30 || NOT_A_NAME.contains(name.toLowerCase(Locale.ROOT))) return "";
  return name;
 }
 static void setWho(SmsTx.T t, String name) {
  t.who = name;
  t.p2p = !name.isEmpty() && name.split(" ").length <= 3 && !SmsTx.MERCHANT.matcher(name).find() && !SmsTx.BRAND.matcher(name).matches();
 }

 /** A format the user wrote, such as "Paid {amount} to {who}". Only plain words and the two markers are allowed. */
 static Pattern template(String tpl) {
  if (tpl == null || !tpl.contains("{amount}") || tpl.length() > 120) return null;
  StringBuilder b = new StringBuilder("(?is)");
  Matcher m = Pattern.compile("\\{amount\\}|\\{who\\}").matcher(tpl); int at = 0; boolean sawWho = false, endsWho = false;
  while (m.find()) {
   if (m.start() > at) b.append(Pattern.quote(tpl.substring(at, m.start())));
   if (m.group().equals("{amount}")) b.append("(?:₹|Rs\\.?|INR)?\\s*(?<amount>[0-9][0-9,]*(?:\\.[0-9]{1,2})?)");
   else if (!sawWho) { b.append("(?<who>[^\\n]{1,40}?)"); sawWho = true; } else b.append("[^\\n]{1,40}?");
   at = m.end(); endsWho = m.group().equals("{who}");
  }
  if (at < tpl.length()) b.append(Pattern.quote(tpl.substring(at)));
  if (endsWho) b.append("\\s*(?:\\n|$)");
  try { return Pattern.compile(b.toString()); } catch (Exception e) { return null; }
 }
 static Hit fromTemplate(Pattern p, boolean credit, String all) {
  Matcher m = p.matcher(all);
  if (!m.find()) return null;
  Hit h = new Hit(); h.credit = credit;
  try { h.t.amount = BankSms.parseMoney(m.group("amount"), null); } catch (Exception e) { return null; }
  if (h.t.amount <= 0) return null;
  String who = ""; try { who = m.group("who"); } catch (Exception ignored) {}
  setWho(h.t, who == null ? "" : clean(who));
  return h;
 }
 static boolean hasAmount(String all) { return SmsTx.MONEY_BEFORE.matcher(all).find() || SmsTx.MONEY_AFTER.matcher(all).find(); }

 // ---- settings ----

 static String label(String pkg) { for (String[] a : APPS) if (a[0].equals(pkg)) return a[1]; return pkg; }
 static boolean known(String pkg) { for (String[] a : APPS) if (a[0].equals(pkg)) return true; return false; }
 static boolean appOn(Store db, String pkg) { return !db.pref("upiApp:" + pkg, "1").equals("0"); }
 static List<String> custom(Store db) {
  List<String> l = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT k FROM prefs WHERE k LIKE 'upiCustom:%' ORDER BY k", null)) { while (c.moveToNext()) l.add(c.getString(0).substring(10)); }
  return l;
 }
 static boolean validPackage(String s) { return s != null && s.length() <= 120 && s.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+"); }
 static boolean allowed(Store db, String pkg) {
  if (pkg == null || pkg.equals("in.aicon.hisab.pro")) return false;
  if (known(pkg)) return appOn(db, pkg);
  if (db.pref("upiCustom:" + pkg, "").equals("1")) return appOn(db, pkg);
  return db.flag("upiGeneric", false) && !SKIP.contains(pkg);
 }
 static long account(Store db, String pkg) {
  for (String k : new String[]{"upiAcc:" + pkg, "upiAccount"}) { try { long id = Long.parseLong(db.pref(k, "0")); if (db.account(id) != null) return id; } catch (Exception ignored) {} }
  return 0;
 }
 static String mode(Store db, String pkg) { String m = db.pref("upiMode:" + pkg, ""); return m.isEmpty() ? db.pref("upiMode", "auto") : m; }
 static int window(Store db) { try { return Math.max(0, Math.min(120, Integer.parseInt(db.pref("upiWindow", "10")))); } catch (Exception e) { return 10; } }
 static long minAmount(Store db) { try { return Math.max(0, Long.parseLong(db.pref("upiMin", "0"))); } catch (Exception e) { return 0; } }
 static boolean inHours(Store db, long when) {
  try {
   int from = Integer.parseInt(db.pref("upiFrom", "-1")), to = Integer.parseInt(db.pref("upiTo", "-1"));
   if (from < 0 || to < 0 || from == to) return true;
   int h = Instant.ofEpochMilli(when).atZone(ZoneId.systemDefault()).getHour();
   return from < to ? h >= from && h < to : h >= from || h < to;
  } catch (Exception e) { return true; }
 }

 /** The small plain file the listener checks first, so it never opens the ledger for an app that is not allowed. It holds package names and two flags only. */
 static void syncGate(Context c, Store db) {
  Set<String> pk = new HashSet<>();
  for (String[] a : APPS) if (appOn(db, a[0])) pk.add(a[0]);
  for (String p : custom(db)) if (appOn(db, p)) pk.add(p);
  c.getSharedPreferences("upi_gate", 0).edit().putBoolean("on", db.flag("upiNotif", false)).putBoolean("generic", db.flag("upiGeneric", false)).putStringSet("pkgs", pk).apply();
 }
 static boolean gateOpen(Context c, String pkg) {
  SharedPreferences g = c.getSharedPreferences("upi_gate", 0);
  if (!g.getBoolean("on", false) || pkg == null) return false;
  if (g.getStringSet("pkgs", Collections.emptySet()).contains(pkg)) return true;
  return g.getBoolean("generic", false) && !SKIP.contains(pkg);
 }
 static boolean accessOn(Context c) {
  try { String s = android.provider.Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners"); return s != null && s.contains(c.getPackageName()); } catch (Exception e) { return false; }
 }

 // ---- one alert ----

 static synchronized Out handle(Store db, String pkg, String title, String text, long when) {
  Out o = new Out();
  if (!db.flag("upiNotif", false) || !allowed(db, pkg)) return o;
  if (when > System.currentTimeMillis() + 300000L) return o;
  if (!inHours(db, when)) return o;
  String all = (title == null ? "" : title) + "\n" + (text == null ? "" : text);
  Hit h = readCustom(db, all);
  if (h == null) h = parse(known(pkg) || db.pref("upiCustom:" + pkg, "").equals("1"), all, db.flag("upiGuard", true));
  if (h == null) { if (hasAmount(all)) log(db, pkg, "Not read as a payment", 0, false, ""); o.result = "Not read as a payment"; return o; }
  o.amount = h.t.amount; o.credit = h.credit;
  String why = ignored(db, h, all);
  if (why != null) { log(db, pkg, why, h.t.amount, h.credit, h.t.who); o.result = why; return o; }
  long account = account(db, pkg);
  if (account == 0) { log(db, pkg, "No account chosen", h.t.amount, h.credit, h.t.who); o.result = "No account chosen"; return o; }
  o.account = account;
  String seen = "upiSeen:" + pkg + ":" + when + ":" + h.t.amount;
  if (!db.pref(seen, "").isEmpty()) { o.result = "Duplicate"; return o; }
  prune(db, "upiSeen:%", when);
  db.setPref(seen, "" + when);
  if (!h.t.utr.isEmpty() && !db.pref("smsTxUtr:" + h.t.utr, "").isEmpty()) { log(db, pkg, "Duplicate", h.t.amount, h.credit, h.t.who); o.result = "Duplicate"; return o; }
  if (!h.credit && !claim(db, "upi", h.t.amount, when)) { log(db, pkg, "Duplicate", h.t.amount, h.credit, h.t.who); o.result = "Duplicate"; return o; }
  if (mode(db, pkg).equals("ask")) { addPending(db, pkg, h, account, when); log(db, pkg, "Waiting for you", h.t.amount, h.credit, h.t.who); o.pending = true; o.result = "Waiting for you"; return o; }
  long id = addEntry(db, pkg, h.t.amount, h.credit, h.t.who, h.t.p2p, account, day(when), h.t.utr);
  log(db, pkg, "Added", h.t.amount, h.credit, h.t.who);
  o.added = id > 0; o.result = "Added";
  return o;
 }
 static Hit readCustom(Store db, String all) {
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT v FROM prefs WHERE k LIKE 'upiPat:%'", null)) {
   while (c.moveToNext()) {
    String[] p = c.getString(0).split("\t", 2); if (p.length < 2) continue;
    Pattern pt = template(p[1]); if (pt == null) continue;
    Hit h = fromTemplate(pt, p[0].equals("credit"), all); if (h != null) return h;
   }
  }
  return null;
 }
 static String ignored(Store db, Hit h, String all) {
  if (h.credit && !db.flag("upiCredit", false)) return "Money received is off";
  if (!h.credit && !db.flag("upiDebit", true)) return "Payments out are off";
  if (h.t.amount < minAmount(db)) return "Below your minimum";
  String words = db.pref("upiIgnore", "").toLowerCase(Locale.ROOT), low = all.toLowerCase(Locale.ROOT);
  for (String w : words.split(",")) { w = w.trim(); if (!w.isEmpty() && low.contains(w)) return "Has a word you ignore"; }
  return null;
 }
 static String day(long when) { return Instant.ofEpochMilli(when).atZone(ZoneId.systemDefault()).toLocalDate().toString(); }

 static long addEntry(Store db, String pkg, long amount, boolean credit, String who, boolean p2p, long account, String day, String utr) {
  Store.Tx x = new Store.Tx(); x.kind = credit ? "income" : "expense"; x.amount = amount; x.day = day; x.account = account;
  x.cat = credit ? incomeCat(db) : category(db, pkg, who, p2p);
  x.note = (who.isEmpty() ? (credit ? "UPI received" : "UPI payment") : SmsTx.pretty(who)) + " · UPI";
  long id = db.save(x);
  if (id > 0) { db.setPref("upiTx:" + id, "" + id); if (!utr.isEmpty()) db.setPref("smsTxUtr:" + utr, "" + id); }
  return id;
 }
 static long category(Store db, String pkg, String who, boolean p2p) {
  String low = who.toLowerCase(Locale.ROOT);
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT k,v FROM prefs WHERE k LIKE 'upiRule:%'", null)) {
   while (c.moveToNext()) { String kw = c.getString(0).substring(8); if (!kw.isEmpty() && low.contains(kw)) { try { long id = Long.parseLong(c.getString(1)); for (Store.Cat k : db.categories("expense")) if (k.id == id) return id; } catch (Exception ignored) {} } }
  }
  try { long id = Long.parseLong(db.pref("upiCat:" + pkg, "0")); for (Store.Cat k : db.categories("expense")) if (k.id == id) return id; } catch (Exception ignored) {}
  SmsTx.T t = new SmsTx.T(); t.who = who; t.p2p = p2p;
  return SmsTx.categoryFor(db, t);
 }
 static long incomeCat(Store db) {
  for (Store.Cat c : db.categories("income")) if (c.name.equalsIgnoreCase("UPI received")) return c.id;
  return db.addCategory("UPI received", "income", "wallet");
 }

 // ---- one-to-one pairing with bank SMS entries ----

 /** True when this payment is new. False when the other source already added the same amount within the window; that one is then used up so a real second payment still goes in. */
 static synchronized boolean claim(Store db, String source, long amount, long when) {
  long now = System.currentTimeMillis(); int win = window(db);
  if (win == 0 || when < now - 3L * 24 * 3600 * 1000) return true;
  String other = source.equals("sms") ? "upi" : "sms"; long span = win * 60000L;
  String prefix = "payRec:" + amount + ":" + other + ":";
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT k,v FROM prefs WHERE k LIKE ?", new String[]{prefix + "%"})) {
   while (c.moveToNext()) {
    if (!c.getString(1).startsWith("0:")) continue;
    long t = Long.parseLong(c.getString(0).substring(prefix.length()));
    if (Math.abs(t - when) <= span) { db.setPref(c.getString(0), "1:" + t); return false; }
   }
  }
  prune(db, "payRec:%", now);
  db.setPref("payRec:" + amount + ":" + source + ":" + when, "0:" + when);
  return true;
 }
 static void prune(Store db, String like, long now) {
  try { db.getWritableDatabase().execSQL("DELETE FROM prefs WHERE k LIKE ? AND CAST(substr(v, instr(v, ':') + 1) AS INTEGER) < ?", new Object[]{like, now - 3L * 24 * 3600 * 1000}); } catch (Exception ignored) {}
 }

 // ---- waiting for the user ----

 static void addPending(Store db, String pkg, Hit h, long account, long when) {
  db.setPref("upiPend:" + when + ":" + h.t.amount, String.join("|", pkg, h.credit ? "c" : "d", "" + account, day(when), h.t.p2p ? "p" : "m", h.t.utr, h.t.who.replace("|", " ")));
 }
 static final class Pend { String key, pkg, day, who, utr; boolean credit, p2p; long amount, account; }
 static List<Pend> pending(Store db) {
  List<Pend> l = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT k,v FROM prefs WHERE k LIKE 'upiPend:%' ORDER BY k DESC", null)) {
   while (c.moveToNext()) {
    String[] p = c.getString(1).split("\\|", -1); if (p.length < 7) continue;
    Pend d = new Pend(); d.key = c.getString(0); d.pkg = p[0]; d.credit = p[1].equals("c"); d.day = p[3]; d.p2p = p[4].equals("p"); d.utr = p[5]; d.who = p[6];
    try { d.account = Long.parseLong(p[2]); d.amount = Long.parseLong(d.key.substring(d.key.lastIndexOf(':') + 1)); } catch (Exception e) { continue; }
    l.add(d);
   }
  }
  return l;
 }
 static boolean confirm(Store db, Pend p) {
  if (db.account(p.account) == null) return false;
  boolean ok = addEntry(db, p.pkg, p.amount, p.credit, p.who, p.p2p, p.account, p.day, p.utr) > 0;
  db.getWritableDatabase().delete("prefs", "k=?", new String[]{p.key});
  return ok;
 }
 static void discard(Store db, Pend p) { db.getWritableDatabase().delete("prefs", "k=?", new String[]{p.key}); }

 // ---- short log: amount, name and result only, never the alert text ----

 static void log(Store db, String pkg, String result, long amount, boolean credit, String who) {
  if (!db.flag("upiLog", false)) return;
  long at = System.currentTimeMillis();
  String k = "upiLog:" + String.format(Locale.ROOT, "%015d", at);
  while (!db.pref(k, "").isEmpty()) k = "upiLog:" + String.format(Locale.ROOT, "%015d", ++at);
  db.setPref(k, String.join("|", label(pkg), result, "" + amount, credit ? "c" : "d", who.replace("|", " ")));
  try { db.getWritableDatabase().execSQL("DELETE FROM prefs WHERE k LIKE 'upiLog:%' AND k NOT IN (SELECT k FROM prefs WHERE k LIKE 'upiLog:%' ORDER BY k DESC LIMIT 100)"); } catch (Exception ignored) {}
 }
 static List<String[]> logLines(Store db) {
  List<String[]> l = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT k,v FROM prefs WHERE k LIKE 'upiLog:%' ORDER BY k DESC LIMIT 100", null)) {
   while (c.moveToNext()) { String[] p = c.getString(1).split("\\|", -1); if (p.length >= 5) l.add(new String[]{c.getString(0).substring(7), p[0], p[1], p[2], p[3], p[4]}); }
  }
  return l;
 }

 static List<Store.Tx> imported(Store db) {
  List<Store.Tx> out = new ArrayList<>();
  try (android.database.Cursor c = db.getReadableDatabase().rawQuery("SELECT v FROM prefs WHERE k LIKE 'upiTx:%'", null)) { while (c.moveToNext()) { try { Store.Tx t = db.txById(Long.parseLong(c.getString(0))); if (t != null) out.add(t); } catch (Exception ignored) {} } }
  out.sort((p, q) -> { int d = q.day.compareTo(p.day); return d != 0 ? d : Long.compare(q.id, p.id); });
  return out;
 }
 static void clearAll(Store db) { db.getWritableDatabase().delete("prefs", "k LIKE 'upiSeen:%' OR k LIKE 'payRec:%' OR k LIKE 'upiTx:%' OR k LIKE 'upiPend:%' OR k LIKE 'upiLog:%'", null); }

 static void notifyOut(Context c, Store db, Out o) {
  if (!db.flag("upiNotify", false) || !(o.added || o.pending)) return;
  try {
   android.app.NotificationManager nm = (android.app.NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
   if (android.os.Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(new android.app.NotificationChannel("hisab_upi", "UPI alerts", android.app.NotificationManager.IMPORTANCE_LOW));
   Store.Acc acc = db.account(o.account); boolean hide = acc != null && Privacy.hidden(db, acc);
   String amt = hide ? "••••" : BankSms.inr(o.amount);
   android.app.Notification.Builder b = android.os.Build.VERSION.SDK_INT >= 26 ? new android.app.Notification.Builder(c, "hisab_upi") : new android.app.Notification.Builder(c);
   b.setSmallIcon(R.drawable.notification_hisab).setContentTitle(o.pending ? "UPI payment to confirm: " + amt : (o.credit ? "Income added: " : "Expense added: ") + amt).setAutoCancel(true);
   android.content.Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
   if (open != null) b.setContentIntent(android.app.PendingIntent.getActivity(c, 951, open, android.app.PendingIntent.FLAG_IMMUTABLE | android.app.PendingIntent.FLAG_UPDATE_CURRENT));
   nm.notify(960 + (int) (System.currentTimeMillis() % 30), b.build());
  } catch (Exception ignored) {}
 }
}
