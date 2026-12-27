/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Separate ledgers on one phone, as many as the person adds. The first keeps its original database file, untouched. */
final class Profiles {
 private Profiles() {}

 private static final String FILE_PREFS = "hisab_profiles";
 private static volatile int current = 0;

 static SharedPreferences prefs(Context c) { return c.getApplicationContext().getSharedPreferences(FILE_PREFS, Context.MODE_PRIVATE); }

 /** Database file for a profile index. Index 0 and 1 keep the names older builds used; the rest are numbered. */
 static String dbName(int index) { return index <= 0 ? "hisab_studio.db" : "hisab_profile" + (index + 1) + ".db"; }

 /** Name of the Drive backup file for the active profile, so one profile never overwrites another profile's backup. */
 static String driveFile() { return driveFile(current); }
 static String driveFile(int index) { return index <= 0 ? "hisab-backup.zip" : "hisab-backup-" + (index + 1) + ".zip"; }

 /** Empty for the first profile, so its files keep their old names; "-N" for the others. Used for per-profile private files. */
 static String suffix(Context c) { int i = active(c); return i == 0 ? "" : "-" + (i + 1); }

 /** How many profiles exist. Older builds stored only a yes/no for a second one. */
 static int count(Context c) {
  SharedPreferences p = prefs(c); int n = p.getInt("count", 0);
  if (n >= 1) return n;
  return p.getBoolean("has2", false) ? 2 : 1;
 }

 static boolean hasSecond(Context c) { return count(c) >= 2; }

 static int active(Context c) {
  int want = prefs(c).getInt("active", 0), i = want >= 0 && want < count(c) ? want : 0;
  current = i; return i;
 }

 /** The database file name for the active profile; used by Store. */
 static String dbName(Context c) { return dbName(active(c)); }

 static String defaultName(int index) { return index == 0 ? "Personal" : index == 1 ? "Work" : "Profile " + (index + 1); }

 static String name(Context c, int index) {
  String n = prefs(c).getString("name" + index, "");
  return n.isEmpty() ? defaultName(index) : n;
 }

 /** Trimmed, single-spaced, at most 20 characters; null when empty. */
 static String cleanName(String s) {
  if (s == null) return null;
  String t = s.replaceAll("\\s+", " ").trim();
  if (t.length() > 20) t = t.substring(0, 20).trim();
  return t.isEmpty() ? null : t;
 }

 static boolean rename(Context c, int index, String raw) {
  String n = cleanName(raw); if (n == null || index < 0 || index >= count(c)) return false;
  prefs(c).edit().putString("name" + index, n).apply(); return true;
 }

 static void setActive(Context c, int index) {
  if (index < 0 || index >= count(c)) return;
  prefs(c).edit().putInt("active", index).commit(); current = index;
 }

 /** Index of the profile after (+1) or before (-1) the active one, going round at the ends. */
 static int step(Context c, int dir) { int n = count(c); return ((active(c) + dir) % n + n) % n; }

 /** Adds a profile with an empty ledger and no demo data, and makes it active. Returns its index. Existing profiles are not opened or changed. */
 static int add(Context c, String rawName) {
  int idx = count(c);
  prefs(c).edit().putInt("count", idx + 1).putBoolean("has2", true).putInt("active", idx).commit(); current = idx;
  String n = cleanName(rawName); if (n != null) prefs(c).edit().putString("name" + idx, n).commit();
  Store s = new Store(c); s.setPref("sample", "0"); s.seedBasics();
  return idx;
 }

 /** Adds the second profile (once). Returns false if it already exists. */
 static boolean addSecond(Context c) { if (hasSecond(c)) return false; add(c, null); return true; }

 static void open(MainActivity a) {
  Kit.page(a, L.t("Profiles"), null, null, c -> {
   LinearLayout hintCard = Ui.card(a); hintCard.setPadding(Ui.dp(16), Ui.dp(14), Ui.dp(16), Ui.dp(14));
   hintCard.addView(Ui.text(a, L.t("Each profile is a separate ledger on this phone. Entries, accounts and settings are not shared between them. Backups and exports cover the active profile only. Tap the round picture on Home to open this list, or swipe up and down on it to move between profiles."), 13.5f, Ui.muted, false));
   c.addView(hintCard, Ui.lpm(-1, -2, 0, 0, 0, 12));
   LinearLayout card = Ui.card(a); int act = active(a); int n = count(a);
   for (int i = 0; i < n; i++) { final int idx = i; if (i > 0) card.addView(Ui.divider(a));
    LinearLayout row = Ui.col(a); row.setPadding(0, Ui.dp(12), 0, Ui.dp(12));
    row.addView(Ui.text(a, name(a, idx), 15.5f, Ui.ink, true)); row.addView(Ui.text(a, idx == act ? L.t("Active. Tap to rename.") : L.t("Tap to switch to this profile. The round picture on Home does the same."), 12.5f, Ui.muted, false));
    Ui.tap(row, () -> { if (idx == act) Sheets.form(a, L.t("Rename profile"), new String[]{L.t("Name")}, new String[]{name(a, idx)}, new int[]{Sheets.TEXT}, "Save", v -> { if (rename(a, idx, v[0])) { a.closeAll(); a.refresh(); open(a); } }, null); else { a.switchProfile(idx); } });
    card.addView(row);
   }
   c.addView(card);
   LinearLayout setCard = Ui.card(a); setCard.setPadding(Ui.dp(18), Ui.dp(2), Ui.dp(18), Ui.dp(2));
   setCard.addView(Settings.item(a, "settings", L.t("Settings"), null, () -> { a.closeAll(); a.settingsSection = ""; Settings.open(a); }));
   c.addView(setCard, Ui.lpm(-1, -2, 0, 16, 0, 0));
   TextView add = Ui.button(a, L.t("Add a profile"), true); c.addView(add, Ui.lpm(-1, -2, 0, 10, 0, 0));
   Ui.tap(add, () -> Sheets.form(a, L.t("Add a profile"), new String[]{L.t("Name (Work, Organisation, Shop...)")}, new String[]{defaultName(count(a))}, new int[]{Sheets.TEXT}, "Add",
    v -> { add(a, v[0]); a.getIntent().putExtra("profileFade", true); a.closeAll(); a.recreate(); }, null));
  });
 }
}
