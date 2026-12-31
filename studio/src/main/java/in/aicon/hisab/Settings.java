/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;

final class Settings {
 /** The one line About shows when the intent model did not load, or null when it did. The chat keeps working on
  *  its own rules either way; this is only so a fallback is never silent. */
 static String intentModelLine(android.content.Context c) {
  String why = IntentLabel.failure(c);
  return why.isEmpty() ? null : L.t("Intent model did not load: ") + why;
 }

 static final String UPDATE_HELP = "Back up, uninstall once, install the new build, restore. This happens once because the signing key changed. Your data stays safe only if you make a backup first.";
 private Settings() {}

 static String bgValue(MainActivity a) {
  if (Bg.isDefault(a.db)) return L.t("Default");
  if (Bg.isPhoto(a.db)) return L.t("My photo");
  return L.t(Bg.name(Bg.id(a.db)));
 }
 static View item(MainActivity a, String icon, String title, String value, Runnable tap) { return item(a, icon, title, value, null, tap); }
 /** Settings row: icon, title with the value as a small line under it (so long values never squeeze the title), and a chevron. */
 static View item(MainActivity a, String icon, String title, String value, String info, Runnable tap) {
  LinearLayout r = Ui.row(a); r.setPadding(0, Ui.dp(13), 0, Ui.dp(13));
  r.addView(Ui.icon(a, icon, 22, Ui.ink), Ui.lpm(Ui.dp(22), Ui.dp(22), 0, 0, 16, 0));
  LinearLayout m = Ui.col(a);
  m.addView(Ui.text(a, title, 15.5f, Ui.ink, true));
  if (value != null) { TextView s = Ui.text(a, value, 13, Ui.muted, false); s.setPadding(0, Ui.dp(3), 0, 0); m.addView(s); }
  r.addView(m, Ui.weight(1));
  r.addView(Ui.icon(a, "right", 18, Ui.muted), Ui.lpm(Ui.dp(18), Ui.dp(18), 10, 0, 0, 0));
  Ui.tap(r, info == null ? tap : () -> infoFirst(a, title, info, tap));
  return r;
 }
 /** First tap on a section explains what it is for, with Skip now and Continue. Shown once per section; the "Section guides" row brings them back. */
 static void infoFirst(MainActivity a, String title, String info, Runnable tap) {
  String key = "infoSeen_" + title;
  if (a.db.flag(key, false)) { tap.run(); return; }
  LinearLayout c = Sheets.sheetBody(a, title);
  TextView t = Ui.text(a, info, 14.5f, Ui.muted, false); t.setPadding(0, 0, 0, Ui.dp(18)); c.addView(t);
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  LinearLayout r = Ui.row(a);
  TextView skip = Ui.button(a, "Skip now", false), go = Ui.button(a, "Continue", true);
  r.addView(skip, Ui.lpm(0, -2, 0, 0, 6, 0)); ((LinearLayout.LayoutParams) skip.getLayoutParams()).weight = 1;
  r.addView(go, Ui.lpm(0, -2, 6, 0, 0, 0)); ((LinearLayout.LayoutParams) go.getLayoutParams()).weight = 1;
  c.addView(r);
  Ui.tap(skip, () -> { a.db.setPref(key, "1"); a.close(ref[0]); });
  Ui.tap(go, () -> { a.db.setPref(key, "1"); a.close(ref[0]); tap.run(); });
  ref[0] = Sheets.show(a, c);
 }
 static View paletteSwatches(MainActivity a) {
  LinearLayout row = Ui.row(a); row.setPadding(0, 0, 0, Ui.dp(10)); String cur = a.db.pref("palette", Palettes.DEFAULT);
  for (String n : Palettes.choices()) {
   int[] sh = Palettes.shades(n); View d = new View(a); boolean on = n.equals(cur); int col = sh == null ? Ui.accentFor(a, "Lime") : 0xFF000000 | sh[3];
   d.setBackground(on ? Ui.outline(col, Ui.ink, 14, 2.2f) : Ui.shape(col, 14)); d.setContentDescription(L.t(n));
   row.addView(d, Ui.lpm(Ui.dp(28), Ui.dp(28), 4, 0, 0, 0)); Ui.tap(d, () -> { a.db.setPref("palette", n); a.restyle(); });
  }
  HorizontalScrollView hs = new HorizontalScrollView(a); hs.setHorizontalScrollBarEnabled(false); hs.addView(row); return hs;
 }

 static void choose(MainActivity a, String title, String key, String[] options, String current, boolean rebuild) {
  List<String> o = Arrays.asList(options);
  Sheets.pick(a, title, o, null, o.indexOf(current), i -> { a.db.setPref(key, o.get(i)); if (key.equals("accent")) a.db.setPref("palette", Palettes.DEFAULT); if (rebuild) a.restyle(); else a.refresh(); });
 }

 /** Every piece of text inside a settings row, lowercased, so a search matches the title and the subtitle. */
 static String rowText(View v) {
  StringBuilder b = new StringBuilder();
  if (v instanceof TextView) { CharSequence t = ((TextView) v).getText(); if (t != null) b.append(t).append(' '); }
  if (v instanceof android.view.ViewGroup) { android.view.ViewGroup g = (android.view.ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) b.append(rowText(g.getChildAt(i))); }
  return b.toString().toLowerCase(java.util.Locale.ROOT);
 }
 static String titleOf(String s) {
  switch (s) {
   case "look": return "Look";
   case "general": return "Language and privacy";
   case "money": return "Money";
   case "ai": return "Hisab AI";
   case "remind": return "Reminders";
   case "data": return "Your data";
   case "about": return "About";
   default: return "Settings";
  }
 }

 static String dailyLimitValue(Store db) {
  long v = 0;
  try {
   v = Long.parseLong(db.pref("dailyLimit", "0"));
  } catch (Exception e) {
  }
  return v > 0 ? Fmt.money(v) : "Off";
 }
 static void editDailyLimit(MainActivity a) {
  long cur = 0;
  try {
   cur = Long.parseLong(a.db.pref("dailyLimit", "0"));
  } catch (Exception e) {
  }
  Sheets.form(a, "Daily spending limit", new String[]{"Limit per day (0 turns off)"}, new String[]{cur > 0 ? Ledger.plain(cur) : ""}, new int[]{Sheets.NUMBER}, "Save", v -> { long lim = v[0].trim().isEmpty() ? 0 : Ledger.parse(v[0].trim()); if (lim < 0) lim = 0; a.db.setPref("dailyLimit", "" + lim); a.refresh(); }, null);
 }

 static void editSaveGoal(MainActivity a) {
  int cur = Habits.goalPct(a.db);
  Sheets.form(a, "Savings rate goal", new String[]{"Share of income to keep each month, percent (0 turns off)"}, new String[]{cur > 0 ? "" + cur : ""}, new int[]{Sheets.NUMBER}, "Save", v -> { int p = 0; try { p = (int) Math.round(Double.parseDouble(v[0].replace(",", ""))); } catch (Exception e) {} a.db.setPref("saveGoalPct", "" + Math.max(0, Math.min(100, p))); a.closeAll(); a.refresh(); Settings.open(a); }, null);
 }

 static String roundUpValue(Store db) {
  long step = RoundUp.step(db);
  if (step == 0) return "Off";
  return "To nearest " + (step == 1000 ? Fmt.money(1000) : Fmt.money(10000)) + " - " + Fmt.money(RoundUp.pot(db)) + " gathered";
 }
 static void editRoundUp(MainActivity a) {
  String cur = a.db.pref("roundUp", "");
  java.util.List<String> labels = java.util.Arrays.asList("Off", "Round each expense up to the next 10", "Round each expense up to the next 100"), codes = java.util.Arrays.asList("", "10", "100");
  Sheets.pick(a, "Round-up saving", labels, null, codes.indexOf(cur), i -> { a.db.setPref("roundUp", codes.get(i)); a.refresh(); });
 }

 static void open(MainActivity a) {
  Store db = a.db; final String section = a.settingsSection;
  Kit.page(a, section.isEmpty() ? "Settings" : titleOf(section), null, null, c -> {

   LinearLayout p = Ui.row(a); p.setBackground(Ui.shape(Ui.surface, 26)); p.setPadding(Ui.dp(18), Ui.dp(16), Ui.dp(18), Ui.dp(16));
   String nm = db.pref("name", "You"); View av = Profile.avatar(a,56); p.addView(av, Ui.lpm(Ui.dp(56), Ui.dp(56), 0, 0, 16, 0));
   LinearLayout m = Ui.col(a);
   m.addView(Ui.big(a, nm, 20, Ui.ink));
   TextView s = Ui.text(a, "Stored only on this phone", 13, Ui.muted, false);
   s.setPadding(0, Ui.dp(5), 0, 0);
   m.addView(s);
   p.addView(m, Ui.weight(1));
   p.addView(Ui.icon(a, "edit", 20, Ui.muted));
   Ui.tap(p, () -> Sheets.form(a, "Your name", new String[]{"Name"}, new String[]{nm}, new int[]{Sheets.TEXT}, "Save", v -> { if (!v[0].isEmpty()) { db.setPref("name", v[0]); a.refresh(); a.refresh(); } }, null));
   c.addView(p);
   TextView photo=Ui.button(a,"Add or change profile picture",false);c.addView(photo,Ui.lpm(-1,-2,0,10,0,0));Ui.tap(photo,()->Profile.choose(a));

   if (section.isEmpty()) {
    LinearLayout hub = Ui.card(a); hub.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(6));
    String[][] secs = {{"moon","Look","Colours, font, text size, home","look"},{"globe","Language and privacy","ഭാഷ, app lock, fingerprint","general"},{"spark","Hisab AI","Model, read and write, history, speed","ai"},{"wallet","Money","Accounts, categories, budgets, goals","money"},{"bell","Reminders","Daily check, money due","remind"},{"share","Your data","Backup, export, import, trash bin","data"},{"info","About","Version, share Hisab","about"}};
    for (int si = 0; si < secs.length; si++) {
     final String id = secs[si][3];
     if (si > 0) hub.addView(Ui.divider(a));
     hub.addView(item(a, secs[si][0], secs[si][1], secs[si][2], () -> { a.settingsSection = id; open(a); a.settingsSection = ""; }));
    }
    hub.addView(Ui.divider(a)); View coffee = item(a, "gift", L.t("Buy the developer a coffee"), L.t("Optional. Scan a UPI QR code"), () -> Brand.supportPage(a)); coffee.setTag("coffeeItem"); hub.addView(coffee);
    hub.setTag("settingsHub");
    /* Search: the hub is a short list of rows, so the field filters the rows that are already on the page instead of
       keeping a second index that could drift from what is shown. A query hides what does not match, hides the
       dividers while it is active, and says so when nothing matches. */
    final android.widget.EditText search = Sheets.field(a, "Search settings", "", Sheets.TEXT); search.setTag("settingsSearch"); search.setTextSize(15);
    final TextView none = Ui.text(a, "No settings match", 14, Ui.muted, false); none.setTag("settingsNone"); none.setVisibility(View.GONE);
    c.addView(search, Ui.lpm(-1, -2, 0, 12, 0, 0));
    c.addView(none, Ui.lpm(-1, -2, 0, 10, 0, 0));
    final java.util.List<View> rows = new java.util.ArrayList<>();
    for (int i = 0; i < hub.getChildCount(); i++) rows.add(hub.getChildAt(i));
    search.addTextChangedListener(new android.text.TextWatcher() {
     public void beforeTextChanged(CharSequence x, int i, int j, int k) { }
     public void onTextChanged(CharSequence x, int i, int j, int k) {
      String q = x.toString().trim().toLowerCase(java.util.Locale.ROOT);
      int shown = 0;
      for (View r : rows) {
       if (!(r instanceof android.view.ViewGroup)) { r.setVisibility(q.isEmpty() ? View.VISIBLE : View.GONE); continue; }
       boolean match = q.isEmpty() || rowText(r).contains(q);
       r.setVisibility(match ? View.VISIBLE : View.GONE);
       if (match && !q.isEmpty()) shown++;
      }
      none.setVisibility(!q.isEmpty() && shown == 0 ? View.VISIBLE : View.GONE);
     }
     public void afterTextChanged(android.text.Editable e) { }
    });
    c.addView(hub);
    return;
   }
   String sec = section;

   if (sec.equals("look")) {
   LinearLayout look = Ui.card(a); look.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(6));
   look.addView(item(a, "moon", "Appearance", db.pref("appearance", "Light"), () -> choose(a, "Appearance", "appearance", new String[]{"System", "Light", "Dark"}, db.pref("appearance", "System"), true)));
   look.addView(Ui.divider(a));
   look.addView(item(a, "spark", "Colour theme", db.pref("palette", Palettes.DEFAULT), () -> choose(a, "Colour theme", "palette", Palettes.choices(), db.pref("palette", Palettes.DEFAULT), true)));
   look.addView(paletteSwatches(a));
   if (!db.pref("palette", Palettes.DEFAULT).equals(Palettes.DEFAULT)) look.addView(item(a, "edit", "Customise this theme", "Change any colour, or reset", () -> customiseTheme(a)));
   look.addView(Ui.divider(a));
   LinearLayout sw = Ui.row(a);
   sw.setPadding(0, Ui.dp(14), 0, Ui.dp(14));
   sw.addView(Ui.text(a, "Accent", 15.5f, Ui.ink, true), Ui.weight(1));
   String cur = db.pref("accent", "Lime");
   for (int i = 0; i < Ui.ACCENT_NAMES.length; i++) {
    final String nmx = Ui.ACCENT_NAMES[i];
    View d = new View(a);
    boolean on = nmx.equals(cur);
    d.setBackground(on ? Ui.outline(Ui.accentFor(a, nmx), Ui.ink, 14, 2.2f) : Ui.shape(Ui.accentFor(a, nmx), 14));
    sw.addView(d, Ui.lpm(Ui.dp(28), Ui.dp(28), 4, 0, 0, 0));
    d.setContentDescription(L.t(nmx));
    Ui.tap(d, () -> { db.setPref("accent", nmx); db.setPref("palette", Palettes.DEFAULT); a.restyle(); });
   }
   HorizontalScrollView colourScroll=new HorizontalScrollView(a);
   colourScroll.setHorizontalScrollBarEnabled(true);
   colourScroll.addView(sw);
   look.addView(colourScroll);
   look.addView(item(a,"settings","All accent colours",cur,()->choose(a,"Accent colour","accent",Ui.ACCENT_NAMES,db.pref("accent","Lime"),true)));
   LinearLayout launcher=Ui.row(a);
   launcher.setPadding(0,Ui.dp(12),0,Ui.dp(12));
   launcher.addView(Ui.text(a,"Match app icon to accent",14,Ui.ink,true),Ui.weight(1));
   Switch match=Ui.toggle(a);
   match.setChecked(db.flag("matchLauncher",true));
   launcher.addView(match);
   match.setOnCheckedChangeListener((v,on)->{db.setPref("matchLauncher",on?"1":"0");LauncherIcons.apply(a);a.toast("Launcher icon may take a moment to refresh",null);});
   look.addView(launcher);
   look.addView(Ui.text(a,"Your launcher may refresh the icon with a short delay. Android themed icons can override these colours.",12,Ui.muted,false),Ui.lpm(-1,-2,0,0,0,12));
   look.addView(Ui.divider(a));
   LinearLayout pb = Ui.row(a);
   pb.setPadding(0, Ui.dp(13), 0, Ui.dp(13));
   pb.addView(Ui.text(a, "Pure black in dark mode", 15.5f, Ui.ink, true), Ui.weight(1));
   ThemeSwitch sh = new ThemeSwitch(a, db.flag("pureBlack", false), on -> { db.setPref("pureBlack", on ? "1" : "0"); a.restyle(); });
   sh.setContentDescription(L.t("Pure black in dark mode"));
   pb.addView(sh, Ui.lp(Ui.dp(64), Ui.dp(48)));
   look.addView(pb);
   look.addView(Ui.divider(a));
   look.addView(item(a, "edit", "Font", db.pref("font", "Inter"), () -> choose(a, "Font", "font", new String[]{"Inter", "System", "Lora", "Poppins"}, db.pref("font", "Inter"), true)));
   look.addView(Ui.divider(a));
   look.addView(item(a, "edit", "Text size", db.pref("textScale", "Standard"), () -> choose(a, "Text size", "textScale", new String[]{"Compact", "Standard", "Large"}, db.pref("textScale", "Standard"), true)));
   look.addView(Ui.divider(a));
   look.addView(item(a, "bell", "Touch and motion", "Vibration and reduce motion", () -> touchAndMotion(a)));
   look.addView(Ui.divider(a));
   look.addView(item(a, "spark", "Custom accent colour", db.pref("accent", "Lime").equals("Custom") ? db.pref("accentHex", "#C7F23A") : "Off", () -> customAccent(a)));
   look.addView(Ui.divider(a));
   look.addView(item(a, "camera", "Background", bgValue(a), () -> BgPicker.open(a)));
   look.addView(Ui.divider(a));
   look.addView(item(a, "glasses", "Glass", db.flag("glassUi", false) ? "On" : "Off", () -> BgPicker.glass(a)));
   look.addView(Ui.divider(a));
   look.addView(item(a, "home", "Customise Home screen", null, () -> HomeCustom.open(a))); c.addView(look);
   }

   if (sec.equals("ai")) {
   LinearLayout ai = Ui.card(a); ai.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(6));
   ai.addView(item(a,"spark","Ask Hisab AI","Chat with a model on this phone",()->ChatPage.open(a))); ai.addView(Ui.divider(a));
   ai.addView(item(a,"download","AI models","Download, delete, phone check",()->ModelsPage.open(a))); ai.addView(Ui.divider(a));
   Privacy.toggle(a,ai,"Read my Hisab data","chatRead",true,()->{});
   ai.addView(Ui.text(a,"The model sees your numbers. Hisab works them out exactly; the model only words them. Off: the model never sees your data.",12,Ui.muted,false),Ui.lpm(-1,-2,0,0,0,8));
   Privacy.toggle(a,ai,"Write to my Hisab data","chatWrite",true,()->{});
   ai.addView(Ui.text(a,"Chat can add, edit or delete entries, always with a Confirm card first.",12,Ui.muted,false),Ui.lpm(-1,-2,0,0,0,8));
   Privacy.toggle(a,ai,"Hisab brain (offline helper for chat)","brainOn",true,null);
   Privacy.toggle(a,ai,"Keep chat memory on this phone","chatSave",true,()->{ a.db.setPref("chatAsked","1"); if(!a.db.flag("chatSave",false)) a.db.setPref("chatLog",""); });
   ai.addView(Ui.divider(a)); ai.addView(item(a,"settings","Speed and threads","Engine details, threads, speed test",()->ChatPage.settings(a)));
   c.addView(ai);
   }

   if (sec.equals("general")) {
   LinearLayout gn = Ui.card(a); gn.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(6));
   gn.addView(item(a,"globe","Language / ഭാഷ",db.pref("language","English"),()->choose(a,"Language / ഭാഷ","language",new String[]{"English","മലയാളം"},db.pref("language","English"),true)));
   gn.addView(Ui.text(a,"Malayalam is a beta interface translation. Technical help may remain in English. Your entries and category names are not changed.",12,Ui.muted,false),Ui.lpm(-1,-2,0,0,0,10));
   gn.addView(Ui.divider(a));
   gn.addView(item(a,"lock","Privacy",null,()->Privacy.open(a))); gn.addView(Ui.divider(a));
   c.addView(gn);   }

   if (sec.equals("money")) {
   LinearLayout mo = Ui.card(a); mo.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(6));
   mo.addView(item(a, "wallet", "Accounts", null, () -> Pages.accounts(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "other", "Categories", null, () -> Pages.categories(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "tag", "Tags", null, () -> Tags.open(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "target", "Budgets", null, () -> Pages.budgets(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "flame", "Goals", null, () -> Pages.goals(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "coin", "Daily spending limit", dailyLimitValue(db), () -> editDailyLimit(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "target", "Savings rate goal", Habits.goalPct(db) > 0 ? Habits.goalPct(db) + "% of income" : "Off", () -> editSaveGoal(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "wallet", "Income sources", null, () -> IncomeSources.open(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "pen", "Money diary", Diary.all(db).size() + " notes", () -> Diary.open(a)));
   mo.addView(Ui.divider(a));
   LinearLayout ms = Ui.row(a);
   ms.setPadding(0, Ui.dp(13), 0, Ui.dp(13));
   ms.addView(Ui.text(a, "Monthly summary notification", 15.5f, Ui.ink, true), Ui.weight(1));
   Switch msw = Ui.toggle(a);
   msw.setChecked(db.flag("monthSummary", false));
   ms.addView(msw);
   msw.setOnCheckedChangeListener((v, on) -> { db.setPref("monthSummary", on ? "1" : "0"); if (on && android.os.Build.VERSION.SDK_INT >= 33) a.requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 5); });
   mo.addView(ms);
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "spark", "Round-up saving", roundUpValue(db), () -> editRoundUp(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "target", "Wishlist", null, () -> Wishlist.open(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "globe", "Trips and events", null, () -> Trips.open(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "spark", "Year in review", "Totals, top categories and the biggest day of " + java.time.Year.now().getValue(), () -> YearReview.open(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "repeat", "Bills and repeats", null, () -> Pages.recurring(a)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "coin", "Currency", db.pref("currency", "INR"), () -> choose(a, "Currency", "currency", Fmt.CURRENCIES, db.pref("currency", "INR"), true)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "ledger", "Number grouping", db.pref("grouping", "Indian"), () -> choose(a, "Number grouping", "grouping", new String[]{"Indian", "International", "None"}, db.pref("grouping", "Indian"), true)));
   mo.addView(Ui.divider(a));
   mo.addView(item(a, "calendar", "Date format", dateStyleName(db.pref("dateStyle", "DMY")), () -> { List<String> labels = Arrays.asList("24 Nov", "Nov 24", "24.11.2026"), codes = Arrays.asList("DMY", "MDY", "NUM"); Sheets.pick(a, "Date format", labels, null, codes.indexOf(db.pref("dateStyle", "DMY")), i -> { db.setPref("dateStyle", codes.get(i)); a.restyle(); }); }));
   mo.addView(Ui.divider(a));
   mo.addView(item(a,"sms","Bank SMS balances","Experimental",()->BankSms.open(a)));
   mo.addView(Ui.divider(a)); View upi=item(a,"bell",L.t("UPI payment alerts"),"Optional. Off until you switch it on",()->UpiPage.open(a)); upi.setTag("upiItem"); mo.addView(upi); c.addView(mo);
   }

   if (sec.equals("remind")) {
   LinearLayout rm = Ui.card(a); rm.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(6));
   LinearLayout rr = Ui.row(a);
   rr.setPadding(0, Ui.dp(14), 0, Ui.dp(14));
   rr.addView(Ui.icon(a, "bell", 22, Ui.ink), Ui.lpm(Ui.dp(22), Ui.dp(22), 0, 0, 16, 0));
   rr.addView(Ui.text(a, "Daily check", 15.5f, Ui.ink, true), Ui.weight(1));
   Switch rs = Ui.toggle(a);
   rs.setChecked(db.flag("remind", false));
   rr.addView(rs);
   rs.setOnCheckedChangeListener((v, on) -> { db.setPref("remind", on ? "1" : "0"); if (on && Build.VERSION.SDK_INT >= 33) a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5); Reminders.schedule(a, db); });
   rm.addView(rr);
   rm.addView(Ui.divider(a));
   int minsRaw = 1230; try { minsRaw = Integer.parseInt(db.pref("remindAt", "1230")); } catch (Exception ignored) { }
   final int mins = minsRaw < 0 || minsRaw > 1439 ? 1230 : minsRaw;
   rm.addView(item(a, "calendar", "Time", String.format(Locale.US, "%d:%02d %s", (mins / 60 + 11) % 12 + 1, mins % 60, mins / 60 >= 12 ? "PM" : "AM"), () -> new android.app.TimePickerDialog(a, (v, h, mi) -> { db.setPref("remindAt", "" + (h * 60 + mi)); Reminders.schedule(a, db); a.refresh(); }, mins / 60, mins % 60, false).show()));
   rm.addView(Ui.divider(a));
   rm.addView(item(a, "people", "Money due reminders", db.flag("autoRemind", false) ? "On" : "Off", () -> AutoRemind.open(a)));
   rm.addView(Ui.divider(a));
   LinearLayout qa = Ui.row(a);
   qa.setPadding(0, Ui.dp(14), 0, Ui.dp(14));
   qa.addView(Ui.icon(a, "spark", 22, Ui.ink), Ui.lpm(Ui.dp(22), Ui.dp(22), 0, 0, 16, 0));
   LinearLayout qm = Ui.col(a);
   qm.addView(Ui.text(a, "Quick-add notification", 15.5f, Ui.ink, true));
   TextView qs = Ui.text(a, "Always in the shade, one tap to note an expense", 12.5f, Ui.muted, false);
   qs.setPadding(0, Ui.dp(3), 0, 0);
   qm.addView(qs);
   qa.addView(qm, Ui.weight(1));
   Switch qt = Ui.toggle(a);
   qt.setChecked(QuickAddNotif.on(db));
   qa.addView(qt);
   rm.addView(qa);
   qt.setOnCheckedChangeListener((v, on) -> { db.setPref("quickAddNotif", on ? "1" : "0"); if (on && Build.VERSION.SDK_INT >= 33) a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5); QuickAddNotif.apply(a, db); });
   c.addView(rm);
   }

   if (sec.equals("data")) {
   LinearLayout da = Ui.card(a); da.setPadding(Ui.dp(18), Ui.dp(6), Ui.dp(18), Ui.dp(6));
   da.addView(item(a,"ledger","Trash bin",null,()->Trash.open(a)));da.addView(Ui.divider(a));
   da.addView(item(a,"lock","Encrypted backup",null,()->Backup.password(a,true)));da.addView(Ui.divider(a));
   da.addView(item(a,"download","Restore encrypted backup",null,()->Backup.password(a,false)));da.addView(Ui.divider(a));
   da.addView(item(a, "spark", "On-device reader", OcrSettings.value(a), "Hisab reads bill photos and screenshots on this phone with PP-OCRv6 small, a free and open-source reader. The two model files are downloaded once and checked against their published SHA-256. Nothing is uploaded.", () -> OcrSettings.open(a)));da.addView(Ui.divider(a));
   if (Undo.available(a, System.currentTimeMillis())) { da.addView(item(a, "download", "Undo last import, clear or restore", null, "Brings back your entries, people and settings as they were before. Available for 24 hours.", () -> Sheets.confirm(a, "Undo last import, clear or restore", L.t("Brings back your entries, people and settings as they were before. Available for 24 hours."), "Undo", () -> Undo.undoNow(a)))); da.addView(Ui.divider(a)); }
   in.aicon.hisab.platform.CloudBackupProvider cb = in.aicon.hisab.platform.Platform.backup();
   if (cb.available(a)) {
   da.addView(item(a, "google", "Google Drive backup", cb.toggleValue(db), "Keeps a copy of everything in the hidden app-data folder of your own Google Drive. After every change you make, the copy is updated to match this phone exactly, including deletions. Only you can see it.", () -> cb.toggle(a)));
   da.addView(Ui.divider(a));
   }
    da.addView(item(a, "bell", "Touch and motion", "Vibration and reduce motion", () -> touchAndMotion(a)));
    da.addView(Ui.divider(a));
    da.addView(item(a, "user", "Profiles", "Active: " + Profiles.name(a, Profiles.active(a)), () -> Profiles.open(a)));
    da.addView(Ui.divider(a));
    da.addView(item(a, "chart", "Pie colours", "Choose the colour of each slice", () -> PieColors.open(a)));
    da.addView(Ui.divider(a));
   if (cb.available(a) && cb.enabled(db)) {
    da.addView(item(a, "upload", "Back up to Google Drive now", cb.backupNowValue(db), "Uploads a fresh copy of all your entries, accounts and attached bills to your own Google Drive right now. Backups also happen on their own after every change.", () -> cb.backupNow(a, false)));
    da.addView(Ui.divider(a));
    da.addView(item(a, "download", "Restore from Google Drive", "Replaces everything on this phone", "Puts the Google Drive copy back on this phone. Everything currently on this phone, including attached photos, is replaced by the backup.", () -> cb.restoreNow(a)));
    da.addView(Ui.divider(a));
    da.addView(item(a, "upload", "Backup limits", "Wi-Fi only, gap between uploads, daily cap", () -> cb.openLimits(a)));
    da.addView(Ui.divider(a));
    da.addView(item(a, "upload", "Include photos and PDFs", cb.images(db) ? "On" : "Off", "Attached bill photos and PDFs go into the Drive copy too. Turn off to keep the backup small.", () -> cb.imagesSwitch(a)));
    da.addView(Ui.divider(a));
    da.addView(item(a, "lock", "Encrypt my backup with a password", cb.encrypted(db) ? "On" : "Off", "Off: restoring needs only your Google sign-in. On: the Drive copy is scrambled with your password, which Hisab keeps only on this phone and cannot recover for you.", () -> cb.encryptSwitch(a)));
    da.addView(Ui.divider(a));
   }
   da.addView(item(a, "share", "Export entries as CSV", "A spreadsheet of your entries to share or save", "Sends all your entries as a CSV file that spreadsheet apps like Excel and Google Sheets can open. Nothing is uploaded anywhere; you choose where it goes.", () -> exportCsv(a)));
   da.addView(Ui.divider(a));
   da.addView(item(a, "share", "Export everything (CSV)", "Entries, accounts, categories, people, budgets, goals, repeats", "One CSV file with the whole app: entries plus your accounts, categories, people, budgets, goals and repeats.", () -> exportEverything(a)));
   da.addView(Ui.divider(a));
   da.addView(item(a, "upload", "Import entries from CSV", "Bring entries in from a file", "Reads a CSV file you choose and adds the entries in it. Entries that already exist are skipped, so importing the same file twice adds nothing.", () -> importCsv(a)));
   da.addView(item(a, "tag", "Re-check Others", "File Others entries by their words", "Looks at expense entries filed under Others and moves the ones whose words clearly mean Food or another category. Nothing is deleted, and you can Undo for 24 hours.", () -> Recheck.ask(a)));
   da.addView(Ui.divider(a));
   da.addView(item(a, "people", "Share a ledger", "A file someone else can import, tags included", "Makes a shared-ledger file of all your entries that another Hisab user can import on their phone. Unlike CSV it keeps tags and entry kinds exactly. Nothing is uploaded; you choose where it goes.", () -> shareLedger(a)));
   da.addView(Ui.divider(a));
   da.addView(item(a, "download", "Import a shared ledger", "Bring in entries shared with you", "Reads a shared-ledger file someone sent you and adds its entries here. Entries that already exist are skipped, so sharing back and forth never duplicates.", () -> importShared(a)));
   da.addView(Ui.divider(a));
   da.addView(item(a, "eye", "Import from screenshots or PDF", "Read another app's exports on this phone", "Reads bank or app statements saved as screenshots or PDF files and turns them into entries you can review. Everything is read on this phone.", () -> OcrImport.open(a)));
   da.addView(Ui.divider(a));
   da.addView(item(a, "bills", "Scan a bill photo", "Items and GST read on this phone", "Take or pick a photo of a bill; Hisab reads the items and GST on this phone and helps you save them as an entry.", () -> BillScan.open(a)));
   da.addView(Ui.divider(a));
   da.addView(item(a, "download", "Statement (PDF)", "Monthly or all-time, with charts", "Creates a PDF statement of your entries for a month or all time. You choose whether to include the pie chart and bar chart, and whether it uses colours or black and white.", () -> pickStatementMonth(a)));
   da.addView(Ui.divider(a));
   da.addView(item(a, "trash", "Clear sample data", db.flag("sample", false) ? "Sample is on" : "Not in use", () -> Sheets.confirm(a, "Clear everything?", "This removes every entry, person, budget and goal on this phone, and starts you with empty cash and bank accounts.", "Clear", () -> Undo.run(a, "clear", () -> { db.wipe(); db.seedBasics(); db.setPref("sample", "0"); a.closeAll(); a.refresh(); Undo.offer(a, "Cleared"); }))));
   if (!db.flag("sample", false)) {
    da.addView(Ui.divider(a));
    da.addView(item(a, "spark", "Load sample data", null, () -> Sheets.confirm(a, "Replace with sample data?", "Your current entries on this phone will be replaced.", "Replace", () -> Undo.run(a, "sample", () -> { Sample.seed(db); a.closeAll(); a.refresh(); Undo.offer(a, "Sample data loaded"); }))));
   }
   c.addView(da);
   }

   if (sec.equals("about")) {
   LinearLayout ab = Ui.card(a);
   ab.addView(Ui.text(a, "Hisab by AiCoN", 16, Ui.ink, true));
   TextView t = Ui.text(a, "Free and open source under GPL-3.0. No ads, no tracking, no server. Your entries stay on this phone. Hisab never charges or adds interest.", 13.5f, Ui.muted, false);
   t.setPadding(0, Ui.dp(8), 0, Ui.dp(10));
   ab.addView(t);
   /* The intent classifier is Hisab's own work: fitted from synthetic rows, no pretrained weights, GPL-3.0-only. */
   TextView cl = Ui.text(a, L.t("Intent classifier: trained by Hisab on synthetic rows, no pretrained model, GPL-3.0-only."), 11.5f, Ui.muted, false);
   cl.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
   ab.addView(cl);
   String intentWhy = intentModelLine(a);
   if (intentWhy != null) {
    TextView iw = Ui.text(a, intentWhy, 11.5f, Ui.muted, false);
    iw.setPadding(0, 0, 0, Ui.dp(8));
    ab.addView(iw);
   }
   TextView vt = Ui.text(a, "Version " + versionName(a) + " test build", 12.5f, Ui.muted, true);
   ab.addView(vt);
   vt.setOnClickListener(v -> { int n = db.pref("vtaps", "0").isEmpty() ? 0 : Integer.parseInt(db.pref("vtaps", "0")); n++; db.setPref("vtaps", "" + n);  });
   String st = a.db.pref("startOpenMs", ""); if (!st.isEmpty()) ab.addView(Ui.text(a, "Last start: opened in " + st + " ms, first screen in " + a.db.pref("startScreenMs", "?") + " ms", 12, Ui.muted, false));
   if (in.aicon.hisab.platform.Platform.update().canUpdate()) { ab.addView(item(a, "download", "Check for updates", "From Hisab's GitHub releases", "Asks GitHub for the newest release. If it is newer than this build, Hisab downloads it, checks its SHA-256 and hands it to Android's installer.", () -> in.aicon.hisab.platform.Platform.update().checkAndOffer(a))); ab.addView(Ui.divider(a)); }
   ab.addView(item(a, "info", "Install says a different certificate?", "Steps for the one-time update after the signing key changed", () -> Sheets.confirm(a, "Install says a different certificate?", UPDATE_HELP, "Got it", () -> { })));
   ab.addView(item(a, "bell", "Last problem", "Shows what went wrong if the app closed. Stays on this phone", () -> CrashLog.show(a)));
   ab.addView(Ui.divider(a), Ui.lpm(-1, -2, 0, 14, 0, 0));
   ab.addView(item(a, "share", "Share Hisab with a friend", "Recommend the app and how to install it", () -> shareHisab(a)));
   ShareBloom bloom = new ShareBloom(a, "Share", () -> shareHisab(a));
   ab.addView(bloom, Ui.lpm(-2, Ui.dp(44), 0, 4, 0, 10));
   ab.addView(item(a, "gift", L.t("Buy the developer a coffee"), L.t("Optional. Scan a UPI QR code"), () -> Brand.supportPage(a)));
   ab.addView(item(a, "info", "Section guides", "Short explanations, shown once per section · tap to see them again", () -> { a.db.getWritableDatabase().delete("prefs", "k LIKE 'infoSeen_%'", null); a.toast("Guides will show again when you open each section", null); a.refresh(); }));
   c.addView(ab);
   LinearLayout note=Ui.card(a);
   LinearLayout nh=Ui.row(a); nh.setGravity(Gravity.CENTER_VERTICAL); nh.addView(Brand.logo(a,40)); TextView nt=Ui.text(a,"A note from AiCoN",18,Ui.ink,true); nt.setPadding(Ui.dp(12),0,0,0); nh.addView(nt); note.addView(nh);
   note.addView(Ui.text(a,"Hisab is a free, open source money app. Your records stay on your phone. This is a test build, so tell us what is broken or missing.",14,Ui.muted,false),Ui.lpm(-1,-2,0,10,0,14));
   String[][] links={{"WhatsApp channel","https://whatsapp.com/channel/0029VawGIGTD38CRJde0fl1c","whatsapp"},{"Telegram community","https://t.me/AiCoN4tech","telegram"},{"AiCoN website","https://aicon-hub.github.io/","globe"}};
   for(int li=0;li<links.length;li++){
    String[] link=links[li];
    if(li>0)note.addView(Ui.divider(a));
    note.addView(item(a,link[2],link[0],null,()->a.launchExternal(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(link[1])))));
   }
   c.addView(note,Ui.lpm(-1,-2,0,18,0,20));
   }
  });
 }

 static void exportCsv(MainActivity a) {
  Intent i = new Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_TEXT, CsvIo.export(a.db)).putExtra(Intent.EXTRA_SUBJECT, "Hisab entries");
  a.launchExternal(Intent.createChooser(i, "Export entries"));
 }

 static void exportEverything(MainActivity a) {
  Store db = a.db; StringBuilder b = new StringBuilder();
  b.append("# Hisab full export ").append(java.time.LocalDate.now()).append('\n');
  b.append("# accounts\nName,Kind,Opening balance\n");
  for (Store.Acc x : db.accounts()) b.append(Ledger.csv(x.name)).append(',').append(x.kind).append(',').append(Ledger.plain(x.opening)).append('\n');
  b.append("# categories\nName,Kind\n");
  for (Store.Cat x : db.categories(null)) b.append(Ledger.csv(x.name)).append(',').append(x.kind).append('\n');
  b.append("# people\nName,Phone\n");
  for (Store.Person x : db.people()) b.append(Ledger.csv(x.name)).append(',').append(Ledger.csv(x.phone)).append('\n');
  b.append("# budgets\nCategory,Monthly limit\n");
  Map<Long, Long> buds = db.budgets(); Map<Long, Store.Cat> cats = db.categoryMap();
  for (Map.Entry<Long, Long> e : buds.entrySet()) {
   Store.Cat ct = cats.get(e.getKey());
   b.append(Ledger.csv(ct == null ? "" : ct.name)).append(',').append(Ledger.plain(e.getValue())).append('\n');
  }
  b.append("# goals\nName,Target,Saved\n");
  for (Store.Goal g : db.goals()) b.append(Ledger.csv(g.name)).append(',').append(Ledger.plain(g.target)).append(',').append(Ledger.plain(g.saved)).append('\n');
  b.append("# recurring\nTitle,Kind,Amount,Account,Category,Period,Next,Active\n");
  Map<Long, Store.Acc> accs = Kit.accMap(db);
  for (Store.Rec r : db.recurring()) b.append(Ledger.csv(r.title)).append(',').append(r.kind).append(',').append(Ledger.plain(r.amount)).append(',').append(Ledger.csv(accs.get(r.account) == null ? "" : accs.get(r.account).name)).append(',').append(Ledger.csv(cats.get(r.cat) == null ? "" : cats.get(r.cat).name)).append(',').append(r.period).append(',').append(r.next).append(',').append(r.active ? "yes" : "no").append('\n');
  b.append("# entries\n").append(CsvIo.export(db));
  Intent i = new Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_TEXT, b.toString()).putExtra(Intent.EXTRA_SUBJECT, "Hisab full export");
  a.launchExternal(Intent.createChooser(i, "Export everything"));
 }

 static void importCsv(MainActivity a) {
  Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("text/*").addCategory(Intent.CATEGORY_OPENABLE);
  a.request(i, d -> {
   final Busy.Handle h = Busy.show(a, "Reading the file", "Checking what is inside...");
   new Thread(() -> {
    try {
     String text = readText(a, d.getData()); java.util.List<String[]> rows = CsvIo.parse(text); boolean mine = AnyCsv.isHisabShape(rows);
     OcrParse.Result found = mine ? null : AnyCsv.detect(rows, java.time.LocalDate.now());
     a.runOnUiThread(() -> { h.close(); csvChosen(a, rows, mine, found); });
    } catch (Exception e) { h.close(); a.runOnUiThread(() -> a.toast("That file could not be read", null)); }
   }, "hisab-read-csv").start();
  });
 }

 private static String readText(MainActivity a, android.net.Uri uri) throws java.io.IOException {
  try (java.io.InputStream in = a.getContentResolver().openInputStream(uri)) {
   java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream(); byte[] chunk = new byte[65536]; int n;
   while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
   return buf.toString("UTF-8");
  }
 }

 private static void csvChosen(MainActivity a, java.util.List<String[]> rows, boolean mine, OcrParse.Result found) {
  if (mine) {
   Sheets.confirm(a, "Import entries?", "Accounts, categories and people named in the file are created when missing. Entries that already exist are skipped, so importing the same file twice adds nothing. Everything stays on this phone.", "Import", () -> Undo.runOff(a, "import", "Importing entries", h -> {
    int[] r = CsvIo.importEntries(a.db, rows, (done, total) -> h.set(done + " of " + total + " rows"));
    return "Imported " + r[0] + (r[1] > 0 ? " · skipped " + r[1] : "");
   }));
  } else if (found.count() == 0) a.toast("Could not find dated entries in that file", null);
  else OcrImport.review(a, found, 1, 0);
 }

 static void shareLedger(MainActivity a) {
  Intent i = new Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_TEXT, SharedLedger.export(a.db)).putExtra(Intent.EXTRA_SUBJECT, "Hisab shared ledger");
  a.launchExternal(Intent.createChooser(i, "Share a ledger"));
 }

 static void importShared(MainActivity a) {
  Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);
  a.request(i, d -> {
   try (java.io.InputStream in = a.getContentResolver().openInputStream(d.getData())) {
    java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream(); byte[] chunk = new byte[8192]; int n;
    while ((n = in.read(chunk)) > 0) buf.write(chunk, 0, n);
    String text = buf.toString("UTF-8");
    if (!SharedLedger.isSharedLedger(text)) { a.toast("That is not a Hisab shared ledger", null); return; }
    Sheets.confirm(a, "Import shared ledger?", "Accounts, categories and people named in the file are created when missing. Entries that already exist, tags included, are skipped, so sharing back and forth never duplicates. Everything stays on this phone.", "Import", () -> {
     Undo.runOff(a, "import", "Importing shared ledger", h -> { int[] r = SharedLedger.importEntries(a.db, text);
      return "Imported " + r[0] + (r[1] > 0 ? " · skipped " + r[1] : ""); });
    });
   } catch (Exception e) { a.toast("That file could not be read", null); }
  });
 }

 static void pickStatementMonth(MainActivity a) {
  List<String> names = new ArrayList<>(); List<java.time.YearMonth> months = new ArrayList<>();
  names.add("All time, every entry"); months.add(null);
  java.time.YearMonth ym = java.time.YearMonth.now();
  for (int i = 0; i < 6; i++) { months.add(ym.minusMonths(i)); names.add(Fmt.month(ym.minusMonths(i))); }
  Sheets.pick(a, "Statement for", names, null, 0, i -> Statement.optionsSheet(a, months.get(i)));
 }

 static String dateStyleName(String s) { return s.equals("MDY") ? "Nov 24" : s.equals("NUM") ? "24.11.2026" : "24 Nov"; }

 /** Custom accent from three colour sliders. */
 static void customAccent(MainActivity a) {
  LinearLayout c = Sheets.sheetBody(a, "Custom accent colour");
  final int[] rgb = new int[3]; int cur = MainActivity.parseHex(a.db.pref("accentHex", "#C7F23A"));
  rgb[0] = (cur >> 16) & 0xFF; rgb[1] = (cur >> 8) & 0xFF; rgb[2] = cur & 0xFF;
  View preview = new View(a); TextView hex = Ui.text(a, "", 14, Ui.muted, true); hex.setGravity(Gravity.CENTER);
  Runnable draw = () -> {
   int col = 0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
   preview.setBackground(Ui.shape(col, 26));
   hex.setText(MainActivity.hexOf(col));
  };
  preview.setLayoutParams(Ui.lp(-1, Ui.dp(56))); c.addView(preview); c.addView(hex, Ui.lpm(-1, -2, 0, 10, 0, 4));
  String[] names = {"Red", "Green", "Blue"};
  for (int i = 0; i < 3; i++) {
   final int idx = i; LinearLayout r = Ui.row(a); r.setPadding(0, Ui.dp(6), 0, Ui.dp(6));
   r.addView(Ui.text(a, names[i], 13.5f, Ui.ink, true), Ui.lp(Ui.dp(56), -2));
   ElasticSlider sb = new ElasticSlider(a); sb.setMax(255); sb.setValue(rgb[i]); sb.setTint(new int[]{0xFFFF6B6B, 0xFF51CF66, 0xFF74C0FC}[i]); sb.setContentDescription(L.t(names[i]));
   r.addView(sb, Ui.weight(1));
   sb.setOnValue(v -> { rgb[idx] = v; draw.run(); });
   c.addView(r);
  }
  draw.run();
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  TextView use = Ui.button(a, "Use this colour", true); c.addView(use, Ui.lpm(-1, -2, 0, 18, 0, 0));
  Ui.tap(use, () -> { a.db.setPref("accentHex", MainActivity.hexOf(0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2])); a.db.setPref("accent", "Custom"); a.db.setPref("palette", Palettes.DEFAULT); a.applyTheme(); a.build(); a.closeAll(); });
  TextView back = Ui.button(a, "Back to named colours", false); c.addView(back, Ui.lpm(-1, -2, 0, 10, 0, 0));
  Ui.tap(back, () -> { if (a.db.pref("accent", "Lime").equals("Custom")) { a.db.setPref("accent", "Lime"); a.applyTheme(); a.build(); } a.close(ref[0]); });
  ref[0] = Sheets.show(a, c);
 }

 /** Lists the seven colours of the chosen theme. Tap one to change it; changes are kept per theme and per light or dark mode. */
 static void customiseTheme(MainActivity a) {
  final String name = a.db.pref("palette", Palettes.DEFAULT); final boolean dk = Ui.dark;
  LinearLayout c = Sheets.sheetBody(a, "Customise this theme");
  c.addView(Ui.text(a, "Changes here apply to the mode you are in now, light or dark.", 12.5f, Ui.muted, false), Ui.lpm(-1, -2, 0, 0, 0, 8));
  final MainActivity.Layer[] ref = new MainActivity.Layer[1];
  int[] now = Palettes.colours(name, dk, a.db.flag("pureBlack", false), Palettes.overrides(a.db, name, dk));
  for (int i = 0; i < Palettes.PARTS.length; i++) {
   final int part = i; LinearLayout r = Ui.row(a); r.setPadding(0, Ui.dp(10), 0, Ui.dp(10));
   View sw = new View(a); sw.setBackground(Ui.outline(now[i], Ui.line, 14, 1.2f)); r.addView(sw, Ui.lpm(Ui.dp(28), Ui.dp(28), 0, 0, 12, 0));
   r.addView(Ui.text(a, Palettes.PARTS[i], 15, Ui.ink, true), Ui.weight(1)); r.addView(Ui.text(a, MainActivity.hexOf(now[i]), 13, Ui.muted, false));
   Ui.tap(r, () -> colourSheet(a, Palettes.PARTS[part], now[part], col -> { a.db.setPref(Palettes.key(name, dk, part), MainActivity.hexOf(col)); a.applyTheme(); a.build(); a.closeAll(); }));
   c.addView(r);
  }
  TextView reset = Ui.button(a, "Reset to the theme colours", false); c.addView(reset, Ui.lpm(-1, -2, 0, 14, 0, 0));
  Ui.tap(reset, () -> { Palettes.reset(a.db, name); a.applyTheme(); a.build(); a.closeAll(); });
  ref[0] = Sheets.show(a, c);
 }

 /** One colour, three sliders. Calls back with the chosen colour. */
 static void colourSheet(MainActivity a, String title, int start, java.util.function.IntConsumer done) {
  LinearLayout c = Sheets.sheetBody(a, title); final int[] rgb = {(start >> 16) & 0xFF, (start >> 8) & 0xFF, start & 0xFF};
  View preview = new View(a); TextView hex = Ui.text(a, "", 14, Ui.muted, true); hex.setGravity(Gravity.CENTER);
  Runnable draw = () -> { int col = 0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2]; preview.setBackground(Ui.shape(col, 26)); hex.setText(MainActivity.hexOf(col)); };
  preview.setLayoutParams(Ui.lp(-1, Ui.dp(56))); c.addView(preview); c.addView(hex, Ui.lpm(-1, -2, 0, 10, 0, 4));
  String[] names = {"Red", "Green", "Blue"};
  for (int i = 0; i < 3; i++) {
   final int idx = i; LinearLayout r = Ui.row(a); r.setPadding(0, Ui.dp(6), 0, Ui.dp(6)); r.addView(Ui.text(a, names[i], 13.5f, Ui.ink, true), Ui.lp(Ui.dp(56), -2));
   ElasticSlider sb = new ElasticSlider(a); sb.setMax(255); sb.setValue(rgb[i]); sb.setTint(new int[]{0xFFFF6B6B, 0xFF51CF66, 0xFF74C0FC}[i]); sb.setContentDescription(L.t(names[i]));
   r.addView(sb, Ui.weight(1));
   sb.setOnValue(v -> { rgb[idx] = v; draw.run(); });
   c.addView(r);
  }
  draw.run(); TextView use = Ui.button(a, "Use this colour", true); c.addView(use, Ui.lpm(-1, -2, 0, 18, 0, 0));
  Ui.tap(use, () -> done.accept(0xFF000000 | (rgb[0] << 16) | (rgb[1] << 8) | rgb[2])); Sheets.show(a, c);
 }

 /** Share the app with a friend: a personal recommendation, not a referral, plus the public download link. */
 static void shareHisab(MainActivity a) {
  String msg = "I like Hisab, so I'm recommending it. It's a simple money diary: quick entries, budgets, dues with people, and backups to your own Google Drive. This is not a referral - join if you want.\n\nGet the latest app here: https://github.com/aicon-hub/hisab/releases\nOpen the newest release, download the APK under Assets, and tap it to install. Android may warn about apps from outside the Play Store; allow it once for this file.";
  try {
   Intent send = new Intent(Intent.ACTION_SEND);
   send.setType("text/plain");
   send.putExtra(Intent.EXTRA_SUBJECT, "Hisab - a simple money diary");
   send.putExtra(Intent.EXTRA_TEXT, msg);
   a.startActivity(Intent.createChooser(send, "Share Hisab"));
  }
  catch (Exception e) { a.toast("No app can share right now", null); }
 }

 /** The installed version name, for the About line. */
 static String versionName(android.content.Context c) {
  try { String v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; return v == null ? "" : v; } catch (Exception e) { return ""; }
 }

 /** Vibration and reduce motion. Reached from Look and from Your data. */
 static void touchAndMotion(MainActivity a) {
  Kit.page(a, "Touch and motion", null, null, vc -> { Privacy.toggle(a, vc, "Vibration on every tap", "haptics", true, () -> Ui.haptics = a.db.flag("haptics", true)); Privacy.toggle(a, vc, "Reduce motion", "reduceMotion", Ui.reduce, () -> Ui.reduce = a.db.flag("reduceMotion", false)); vc.addView(Ui.text(a, Ui.motion(vc) ? "Animations are on now." : (Ui.reduce ? "Animations are off now because Reduce motion is on." : "Animations are off now because the phone's animation scale is off (Developer options or battery saver)."), 13, Ui.ink, true)); vc.addView(Ui.text(a, "Turns off slide, fade and chart animations. Starts on by default for phones with little memory. Also follows the Android setting that removes animations.", 13, Ui.muted, false)); vc.addView(Ui.text(a, "A light tick on every tap, key and switch, a firmer buzz when something is saved, and a double buzz for a wrong PIN. Uses the vibration motor directly as an alarm-type vibration, so it works even if the phone's own touch vibration is off. Silent mode may still mute it on some phones.", 13, Ui.muted, false)); });
 }
}
