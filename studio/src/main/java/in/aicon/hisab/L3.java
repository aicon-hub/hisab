/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Stage 3 (1.0.40): Malayalam for sentences with numbers, dates and joined parts, plus the literal strings the screen audit found missing. */
final class L3 {
 private L3() {}
 private static final String[] EN_M = {"Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
 private static final String[] ML_M = {"ജനു", "ഫെബ്", "മാർ", "ഏപ്രി", "മേയ്", "ജൂൺ", "ജൂലൈ", "ഓഗ", "സെപ്", "ഒക്ടോ", "നവം", "ഡിസം"};
 private static final String[] EN_D = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};
 private static final String[] ML_D = {"തിങ്കൾ", "ചൊവ്വ", "ബുധൻ", "വ്യാഴം", "വെള്ളി", "ശനി", "ഞായർ"};
 private static final String[] ML_D1 = {"തി", "ചൊ", "ബു", "വ്യാ", "വെ", "ശ", "ഞാ"};
 private static final String AMT = "(₹[0-9][0-9,.]*k?)";
 /** Pattern, Malayalam format. $1, $2 are the captured parts; capture text that is itself a phrase is translated first. */
 private static final String[][] RULES = {
  {"Not downloaded · (.+) · 9\\.4 MB finder plus 20\\.2 MB reader", "ഡൗൺലോഡ് ചെയ്തിട്ടില്ല · $1 · 9.4 MB ഫൈൻഡർ + 20.2 MB റീഡർ"},
  {"Downloaded · (.+) · reads on this phone", "ഡൗൺലോഡ് ചെയ്തു · $1 · ഈ ഫോണിൽ വായിക്കുന്നു"},
  {"Not downloaded · (.+)", "ഡൗൺലോഡ് ചെയ്തിട്ടില്ല · $1"},
  {"Downloaded · (.+)", "ഡൗൺലോഡ് ചെയ്തു · $1"},
  {"Moved (\\d+) entries out of Others", "$1 എൻട്രികൾ 'മറ്റുള്ളവ'യിൽ നിന്ന് മാറ്റി"},
  {"Deleting (\\d+) entries", "$1 എൻട്രികൾ ഇല്ലാതാക്കുന്നു"},
  {"Deleted (\\d+)\\. Undo here, or restore from the Trash\\.", "$1 എണ്ണം ഇല്ലാതാക്കി. ഇവിടെ Undo ചെയ്യാം, അല്ലെങ്കിൽ ട്രാഷിൽ നിന്ന് തിരികെ എടുക്കാം."},
  {"(\\d+) percent used", "$1 ശതമാനം ഉപയോഗിച്ചു"},
  {AMT + " left", "$1 ബാക്കി"},
  {AMT + " spent that day", "ആ ദിവസം $1 ചെലവായി"},
  {AMT + " spent", "$1 ചെലവായി"},
  {AMT + " less than last month", "കഴിഞ്ഞ മാസത്തേക്കാൾ $1 കുറവ്"},
  {AMT + " more than last month", "കഴിഞ്ഞ മാസത്തേക്കാൾ $1 കൂടുതൽ"},
  {"avg " + AMT + " a day", "ദിവസം ശരാശരി $1"},
  {"Download (\\d[\\d.]* (?:GB|MB))", "$1 ഡൗൺലോഡ് ചെയ്യുക"},
  {"(\\d[\\d.]* (?:GB|MB)) download, needs (\\d+) GB memory\\. Q4 quantised\\.", "$1 ഡൗൺലോഡ്, $2 GB മെമ്മറി വേണം. Q4 ക്വാണ്ടൈസ്ഡ്."},
  {"(.+) is (\\d[\\d.]* (?:GB|MB))\\. This phone is not on Wi-Fi, so this uses mobile data\\. It is downloaded once and kept on the phone\\.", "$1 $2 ആണ്. ഈ ഫോൺ Wi-Fi-ല് അല്ല, അതിനാൽ മൊബൈൽ ഡാറ്റ ഉപയോഗിക്കും. ഒരിക്കൽ മാത്രം ഡൗൺലോഡ് ചെയ്ത് ഫോണിൽ സൂക്ഷിക്കും."},
  {"(\\d+) people who owe you have no number saved, so are not reminded\\. Add numbers in People to include them\\.", "$1 പേരുടെ ഫോൺ നമ്പർ സൂക്ഷിച്ചിട്ടില്ല, അതിനാൽ ഓർമ്മപ്പെടുത്തൽ പോകുന്നില്ല. ആളുകൾ എന്നതിൽ നമ്പർ ചേർക്കൂ."},
  {"The items add up to (.+) with GST and discounts, but the bill says (.+)\\. Check the rows before saving\\.", "GST-യും കിഴിവുകളും ചേർത്ത് ഇനങ്ങളുടെ ആകെ തുക $1 ആണ്, ബിൽ പറയുന്നത് $2 എന്നാണ്. സൂക്ഷിക്കുന്നതിന് മുൻപ് വരികൾ പരിശോധിക്കുക."},
  {"Download (.+) · (.+)", "$1 · $2 ഡൗൺലോഡ് ചെയ്യുക"},
  {"(.+) download, needs (\\d+) GB memory\\. (.+) quantised\\. Licence (.+)\\.", "$1 ഡൗൺലോഡ്, $2 GB മെമ്മറി വേണം. $3 ക്വാണ്ടൈസ്ഡ്. ലൈസൻസ് $4."},
  {"Resume (.+) · (.+)", "$1 · $2 വീണ്ടും ഡൗൺലോഡ് ചെയ്യുക"},
  {"(\\d+)%  (.+) of (.+)", "$1%  $3-ൽ $2"},
  {"Partly downloaded: (.+) of (.+)\\. Tapping again carries on from there\\.", "$2-ൽ $1 ഡൗൺലോഡ് ചെയ്തു. വീണ്ടും അമർത്തിയാൽ ബാക്കി തുടരും."},
  {"(\\d[\\d.]* (?:GB|MB)) will be downloaded from huggingface\\.co\\. Models are not used yet\\.", "$1 huggingface.co-ൽ നിന്ന് ഡൗൺലോഡ് ചെയ്യും. മോഡലുകൾ ഇപ്പോൾ ഉപയോഗിക്കുന്നില്ല."},
  {"Active: (.+)", "സജീവം: $1"},
  {"You kept (\\d+)% of what came in", "വരുമാനത്തിന്റെ $1% നിങ്ങൾ മിച്ചം പിടിച്ചു"},
  {"Notes kept on (\\d+) days of (\\d+)", "$2-ൽ $1 ദിവസം കുറിപ്പുകൾ എഴുതി"},
  {"UPI ID: (.+)", "UPI ഐഡി: $1"},
  {"(\\d+) waiting", "$1 കാത്തിരിക്കുന്നു"},
  {"(\\d+) min", "$1 മിനിറ്റ്"},
  {"(\\d+):00 to (\\d+):00", "$1:00 മുതൽ $2:00 വരെ"},
  {"Would add an expense of (\\S+) to (.+)", "$2-ന് $1 ചെലവ് ചേർക്കും"},
  {"Would add an expense of (\\S+)", "$1 ചെലവ് ചേർക്കും"},
  {"Would add income of (\\S+) to (.+)", "$2-ൽ നിന്ന് $1 വരുമാനം ചേർക്കും"},
  {"Would add income of (\\S+)", "$1 വരുമാനം ചേർക്കും"},
  {"Over by (.+)", "$1 അധികം"},
  {"Version (.+) test build", "പതിപ്പ് $1 ടെസ്റ്റ് ബിൽഡ്"},
  {"Last start: opened in (.+) ms, first screen in (.+) ms", "അവസാന തുടക്കം: $1 ms-ൽ തുറന്നു, ആദ്യ സ്ക്രീൻ $2 ms-ൽ"},
  {"Biggest day: (.+)", "ഏറ്റവും വലിയ ദിവസം: $1"},
  {"At this pace, (.+) ends around " + AMT, "ഈ വേഗത്തിൽ പോയാൽ $1 അവസാനിക്കുമ്പോൾ ചെലവ് ഏകദേശം $2 ആകും"},
  {"This month so far: " + AMT + "\\s+·\\s+same (\\d+) days last month: " + AMT, "ഈ മാസം ഇതുവരെ: $1  ·  കഴിഞ്ഞ മാസത്തെ ഇതേ $2 ദിവസം: $3"},
  {"Weekdays " + AMT + " a day on average - weekends " + AMT + "\\.", "പ്രവൃത്തി ദിവസങ്ങളിൽ ദിവസം ശരാശരി $1, വാരാന്ത്യങ്ങളിൽ $2."},
  {"Darker days had more spending\\. Highest: " + AMT + " in one day\\.", "കൂടുതൽ കടും നിറമുള്ള ദിവസങ്ങളിൽ ചെലവ് കൂടുതലായിരുന്നു. ഏറ്റവും കൂടുതൽ: ഒരു ദിവസം $1."},
  {"Brighter days had more spending\\. Highest: " + AMT + " in one day\\.", "കൂടുതൽ തെളിഞ്ഞ നിറമുള്ള ദിവസങ്ങളിൽ ചെലവ് കൂടുതലായിരുന്നു. ഏറ്റവും കൂടുതൽ: ഒരു ദിവസം $1."},
  {"Totals, top categories and the biggest day of (\\d+)", "$1-ലെ ആകെ തുക, പ്രധാന വിഭാഗങ്ങൾ, ഏറ്റവും വലിയ ദിവസം"},
  {"(\\d+)-day entry streak", "$1 ദിവസമായി തുടർച്ചയായി എൻട്രി ചേർക്കുന്നു"},
  {"(\\d+) of (\\d+) rows", "$2 വരികളിൽ $1"},
  {"Hisab data: (.+)", "ഹിസാബ് ഡാറ്റ: $1"},
  {"Read (on|off)", "വായന $1"},
  {"Write (on|off)", "എഴുത്ത് $1"},
  {"Model page and licence: (\\S+)", "മോഡൽ പേജും ലൈസൻസും: $1"},
  {"Where it went in (\\d+)", "$1-ൽ എവിടേക്ക് പോയി"},
  {"Income " + AMT + " · Spent " + AMT + " · Kept " + AMT, "വരുമാനം $1 · ചെലവ് $2 · മിച്ചം $3"},
  {"Automatic uploads wait at least (\\d+) minutes between each other and stop after (\\d+) a day\\. Anything blocked goes up the next time Hisab opens or closes\\. Back up now is never limited\\.", "ഓട്ടോമാറ്റിക് അപ്‌ലോഡുകൾ തമ്മിൽ കുറഞ്ഞത് $1 മിനിറ്റ് ഇടവേള എടുക്കും, ദിവസം $2 എണ്ണത്തിന് ശേഷം നിർത്തും. തടഞ്ഞവ അടുത്ത തവണ ഹിസാബ് തുറക്കുമ്പോഴോ അടയ്ക്കുമ്പോഴോ പോകും. \"ഇപ്പോൾ ബാക്കപ്പ് ചെയ്യുക\" ഒരിക്കലും പരിമിതപ്പെടുത്തില്ല."},
  {"Showing (\\d+) of (\\d+)", "$2 എണ്ണത്തിൽ $1 കാണിക്കുന്നു"},
  {"(\\d+) notes", "$1 കുറിപ്പ്"},
  {"(\\d+) days", "$1 ദിവസം"},
  {"(\\d+) entries", "$1 എൻട്രി"},
 };
 private static final Pattern[] PATS = new Pattern[RULES.length];
 static { for (int i = 0; i < RULES.length; i++) PATS[i] = Pattern.compile(RULES[i][0]); }

 /** Malayalam for a sentence the exact table lacks, or null when no rule fits. */
 static String guess(String s) {
  String trimmed = s.trim();
  if (!trimmed.equals(s) && !trimmed.isEmpty()) { String t = L.t(trimmed); if (!t.equals(trimmed)) return s.substring(0, s.indexOf(trimmed)) + t + s.substring(s.indexOf(trimmed) + trimmed.length()); }
  String d = date(s); if (d != null) return d;
  if (s.contains(" · ") || s.contains("  ·  ")) { String j = joined(s); if (j != null) return j; }
  for (int i = 0; i < PATS.length; i++) {
   Matcher m = PATS[i].matcher(s);
   if (m.matches()) return fill(RULES[i][1], m);
  }
  return null;
 }

 private static String fill(String fmt, Matcher m) {
  String out = fmt;
  for (int g = m.groupCount(); g >= 1; g--) { String part = m.group(g); String t = L.ML.get(part); if (t == null) t = value(part); out = out.replace("$" + g, t); }
  return out;
 }
 private static String value(String p) { if (p.equals("on")) return "ഓൺ"; if (p.equals("off")) return "ഓഫ്"; String g = date(p); return g != null ? g : p; }

 private static String joined(String s) {
  String sep = s.contains("  ·  ") ? "  ·  " : " · ";
  String[] parts = s.split(Pattern.quote(sep)); StringBuilder b = new StringBuilder(); boolean any = false;
  for (int i = 0; i < parts.length; i++) {
   String t = L.t(parts[i]); if (!t.equals(parts[i])) any = true; if (i > 0) b.append(sep); b.append(t);
  }
  return any ? b.toString() : null;
 }

 /** "28 Nov", "Fri, 23 Oct", "22 Nov - 28 Nov", with the swipe hint. */
 static String date(String s) {
  Matcher r = Pattern.compile("(\\d{1,2}) (\\w{3}) - (\\d{1,2}) (\\w{3})(.*)").matcher(s);
  if (r.matches() && month(r.group(2)) != null && month(r.group(4)) != null) {
   String tail = r.group(5).replace(" · swipe right for earlier", " · നേരത്തേതിന് വലത്തോട്ട് സ്വൈപ്പ് ചെയ്യുക");
   return r.group(1) + " " + month(r.group(2)) + " - " + r.group(3) + " " + month(r.group(4)) + tail;
  }
  Matcher m = Pattern.compile("(?:(\\w{3}), )?(\\d{1,2}) (\\w{3})").matcher(s);
  if (!m.matches() || month(m.group(3)) == null) return null;
  String day = m.group(1) == null ? "" : weekday(m.group(1));
  if (m.group(1) != null && day == null) return null;
  return (day.isEmpty() ? "" : day + ", ") + m.group(2) + " " + month(m.group(3));
 }
 private static String month(String e) { for (int i = 0; i < 12; i++) if (EN_M[i].equals(e)) return ML_M[i]; return null; }
 private static String weekday(String e) { for (int i = 0; i < 7; i++) if (EN_D[i].equals(e)) return ML_D[i]; return null; }

 /** Seven-day chart summary such as "M ₹300, T ₹1,420, ...": one letter per weekday in Malayalam. */
 static String weekChart(String s) {
  if (!s.matches("M " + AMT + ", T .*, S " + AMT)) return null;
  String[] p = s.split(", "); if (p.length != 7) return null;
  StringBuilder b = new StringBuilder();
  for (int i = 0; i < 7; i++) { if (i > 0) b.append(", "); b.append(ML_D1[i]).append(p[i].substring(1)); }
  return b.toString();
 }

 static void load() {
  L.add("Importing shared ledger", "പങ്കിട്ട ലെഡ്ജർ ഇറക്കുമതി ചെയ്യുന്നു");
  L.add("Add a profile", "പ്രൊഫൈൽ ചേർക്കുക");
  L.add("Name (Work, Organisation, Shop...)", "പേര് (ജോലി, സ്ഥാപനം, കട...)");
  L.add("Settings. Swipe up or down to change profile.", "സെറ്റിംഗ്സ്. പ്രൊഫൈൽ മാറ്റാൻ മുകളിലേക്കോ താഴേക്കോ സ്വൈപ്പ് ചെയ്യുക.");

  L.add("Each profile is a separate ledger on this phone. Entries, accounts and settings are not shared between them. Backups and exports cover the active profile only. Tap the round picture on Home to open this list, or swipe up and down on it to move between profiles.", "ഓരോ പ്രൊഫൈലും ഈ ഫോണിലെ വേറിട്ട ഒരു ലെഡ്ജറാണ്. എൻട്രികളും അക്കൗണ്ടുകളും ക്രമീകരണങ്ങളും അവയ്ക്കിടയിൽ പങ്കിടുന്നില്ല. ബാക്കപ്പും എക്സ്പോർട്ടും സജീവമായ പ്രൊഫൈലിന് മാത്രം. ഈ ലിസ്റ്റ് തുറക്കാൻ ഹോമിലെ വൃത്താകൃതിയിലുള്ള ചിത്രത്തിൽ ടാപ്പ് ചെയ്യുക, അല്ലെങ്കിൽ അതിൽ മുകളിലേക്കും താഴേക്കും സ്വൈപ്പ് ചെയ്ത് പ്രൊഫൈലുകൾ മാറ്റുക.");
  L.add("Active. Tap to rename.", "സജീവം. പേരുമാറ്റാൻ ടാപ്പ് ചെയ്യുക.");
  L.add("Tap to switch to this profile. The round picture on Home does the same.", "ഈ പ്രൊഫൈലിലേക്ക് മാറാൻ ടാപ്പ് ചെയ്യുക. ഹോമിലെ വൃത്താകൃതിയിലുള്ള ചിത്രവും ഇതേ കാര്യം ചെയ്യും.");
  L.add("by AiCoN", "AiCoN-ന്റെ");
  L.add("Support the developer", "ഡെവലപ്പറെ പിന്തുണയ്ക്കുക");
  L.add("Good morning", "സുപ്രഭാതം");
  L.add("Good afternoon", "ശുഭ ഉച്ച");
  L.add("Good evening", "ശുഭ സായാഹ്നം");
  L.add("Good night", "ശുഭ രാത്രി");
  L.add("Buy the developer a coffee", "ഡെവലപ്പർക്ക് ഒരു കാപ്പി വാങ്ങുക");
  L.add("Optional. Scan a UPI QR code", "നിർബന്ധമല്ല. UPI QR കോഡ് സ്കാൻ ചെയ്യുക");
  L.add("Scan it with any UPI app", "ഏത് UPI ആപ്പ് കൊണ്ടും സ്കാൻ ചെയ്യുക");
  L.add("Tap the QR to open your UPI app", "UPI ആപ്പ് തുറക്കാൻ QR ടാപ്പ് ചെയ്യുക");
  L.add("UPI QR code. Tap to open your UPI app", "UPI QR കോഡ്. UPI ആപ്പ് തുറക്കാൻ ടാപ്പ് ചെയ്യുക");
  L.add("Copy UPI ID", "UPI ID പകർത്തുക");
  L.add("Open in a UPI app", "UPI ആപ്പിൽ തുറക്കുക");
  L.add("UPI payment alerts", "UPI പേയ്മെന്റ് അലേർട്ടുകൾ");
  L.add("A downloaded model runs in Ask Hisab under \"All-model answers\" (needs the small AI engine, offered there). \"Hisab only answers\" never uses a model and answers only from your own data.", "ഡൗൺലോഡ് ചെയ്ത മോഡൽ Ask Hisab-ൽ \"All-model answers\"-ന് കീഴിൽ പ്രവർത്തിക്കുന്നു (ചെറിയ AI എൻജിൻ വേണം, അവിടെ തന്നെ ലഭ്യമാണ്). \"Hisab only answers\" മോഡൽ ഉപയോഗിക്കുന്നില്ല, നിങ്ങളുടെ സ്വന്തം ഡാറ്റയിൽ നിന്ന് മാത്രം ഉത്തരം നൽകുന്നു.");
  L.add("Same payment in SMS and in the app", "SMS-ലും ആപ്പിലും ഒരേ പേയ്മെന്റ്");
  L.add("Allow screenshots", "സ്ക്രീൻഷോട്ടുകൾ അനുവദിക്കുക");
  L.add("On by default: screenshots, screen recording and the recent-app preview work as they do in any app. Turn it off to block them with Android screen protection. Phones that had the older block switched on start blocked until this is turned on.", "സ്വതവേ ഓണാണ്: സ്ക്രീൻഷോട്ട്, സ്ക്രീൻ റെക്കോർഡിംഗ്, സമീപകാല ആപ്പ് പ്രിവ്യൂ എന്നിവ മറ്റ് ആപ്പുകളിലെപ്പോലെ പ്രവർത്തിക്കും. തടയാൻ ഇത് ഓഫ് ചെയ്യുക. പഴയ തടയൽ ഓണായിരുന്ന ഫോണുകൾ ഇത് ഓൺ ചെയ്യുന്നതുവരെ തടഞ്ഞിരിക്കും.");
  L.add("Show my PIN hint", "എന്റെ പിൻ സൂചന കാണിക്കുക");
  L.add("Unlock with fingerprint", "വിരലടയാളം ഉപയോഗിച്ച് തുറക്കുക");
  L.add("Search settings", "ക്രമീകരണങ്ങൾ തിരയുക");
  L.add("No settings match", "ഒരു ക്രമീകരണവും ഒത്തുപോകുന്നില്ല");
  L.add("Section guides", "വിഭാഗ ഗൈഡുകൾ");
  L.add("Sender families tested with synthetic examples: SBI, HDFC, ICICI, Axis, Kotak, PNB, Canara, Union, Bank of India, Bank of Baroda, Indian Overseas, Indian Bank, Federal, South Indian, IDFC FIRST, YES, IDBI, AU, RBL, Bandhan. Formats need an account ending and explicit INR/Rs amounts. INR is kept even if your ledger uses another currency. Newer messages replace older snapshots; signed and DR balances are supported. A snapshot over seven days old is labelled older, and is never a live-balance guarantee. These are not bank-certified integrations.", "സിന്തറ്റിക് ഉദാഹരണങ്ങളോടെ പരിശോധിച്ച അയക്കാർ: SBI, HDFC, ICICI, Axis, Kotak, PNB, Canara, Union, Bank of India, Bank of Baroda, Indian Overseas, Indian Bank, Federal, South Indian, IDFC FIRST, YES, IDBI, AU, RBL, Bandhan. ഫോർമാറ്റുകൾക്ക് അക്കൗണ്ടിന്റെ അവസാന അക്കങ്ങളും വ്യക്തമായ INR/Rs തുകയും വേണം. നിങ്ങളുടെ ലെഡ്ജർ മറ്റൊരു കറൻസി ഉപയോഗിച്ചാലും INR അതേപടി സൂക്ഷിക്കും. പുതിയ സന്ദേശങ്ങൾ പഴയ സ്നാപ്പ്ഷോട്ടുകൾ മാറ്റും; signed, DR ബാലൻസുകൾ പിന്തുണയ്ക്കുന്നു. ഏഴ് ദിവസത്തിൽ കൂടുതൽ പഴയ സ്നാപ്പ്ഷോട്ട് പഴയതെന്ന് അടയാളപ്പെടുത്തും, അത് തത്സമയ ബാലൻസ് ഉറപ്പല്ല. ഇവ ബാങ്ക് സാക്ഷ്യപ്പെടുത്തിയ ഇന്റഗ്രേഷനുകളല്ല.");
  L.add("Share Hisab with a friend", "ഒരു സുഹൃത്തിന് ഹിസാബ് പങ്കിടുക");
  L.add("Share a ledger", "ഒരു ലെഡ്ജർ പങ്കിടുക");
  L.add("Short explanations, shown once per section · tap to see them again", "ചെറിയ വിശദീകരണങ്ങൾ, ഓരോ വിഭാഗത്തിലും ഒരിക്കൽ കാണിക്കും · വീണ്ടും കാണാൻ ടാപ്പ് ചെയ്യുക");
  L.add("Show a notice when an entry is added", "എൻട്രി ചേർക്കുമ്പോൾ അറിയിപ്പ് കാണിക്കുക");
  L.add("Shows what went wrong if the app closed. Stays on this phone", "ആപ്പ് അടഞ്ഞുപോയാൽ എന്ത് തെറ്റിപ്പോയെന്ന് കാണിക്കും. ഈ ഫോണിൽ തന്നെ നിൽക്കും");
  L.add("Six months", "ആറ് മാസം");
  L.add("Skip offers, codes and requests", "ഓഫറുകൾ, കോഡുകൾ, അഭ്യർത്ഥനകൾ ഒഴിവാക്കുക");
  L.add("Small and quick. English first.", "ചെറുതും വേഗവുമുള്ളത്. ആദ്യം ഇംഗ്ലീഷ്.");
  L.add("Smallest amount to add", "ചേർക്കാനുള്ള ഏറ്റവും ചെറിയ തുക");
  L.add("Smallest and fastest. Short answers, weak Malayalam.", "ഏറ്റവും ചെറുതും വേഗവുമുള്ളത്. ചെറിയ ഉത്തരങ്ങൾ, ദുർബലമായ മലയാളം.");
  L.add("Some transactions arrive with no SMS at all, and some send two or three alerts. Repeated alerts for the same amount, day and person collapse into one entry, and a matching UPI reference is used when present. Transactions with no SMS never appear: the balance difference below flags them, and you can add the entry yourself.", "ചില ഇടപാടുകൾക്ക് SMS ഒന്നും വരില്ല, ചിലതിന് രണ്ടോ മൂന്നോ അലേർട്ടുകൾ വരും. ഒരേ തുക, ദിവസം, വ്യക്തി എന്നിവയ്ക്കുള്ള ആവർത്തിച്ചുള്ള അലേർട്ടുകൾ ഒരു എൻട്രിയായി ചേരും, ഉള്ളപ്പോൾ ഒത്തുപോകുന്ന UPI റഫറൻസ് ഉപയോഗിക്കും. SMS ഇല്ലാത്ത ഇടപാടുകൾ വരില്ല: താഴെയുള്ള ബാലൻസ് വ്യത്യാസം അവ അടയാളപ്പെടുത്തും, എൻട്രി നിങ്ങൾക്ക് തന്നെ ചേർക്കാം.");
  L.add("Speed and threads", "വേഗതയും ത്രെഡുകളും");
  L.add("Spending calendar", "ചെലവ് കലണ്ടർ");
  L.add("Statement (PDF)", "സ്റ്റേറ്റ്മെന്റ് (PDF)");
  L.add("Step 1: the AI engine (about 7 MB)", "ഘട്ടം 1: AI എൻജിൻ (ഏകദേശം 7 MB)");
  L.add("Step 3: your balance shows below once a bank message arrives. Tap Scan last 30 days under More options to catch up now.", "ഘട്ടം 3: ബാങ്ക് സന്ദേശം വന്നാൽ നിങ്ങളുടെ ബാലൻസ് താഴെ കാണാം. ഇപ്പോൾ കണ്ടെത്താൻ More options-ന് കീഴിൽ Scan last 30 days ടാപ്പ് ചെയ്യുക.");
  L.add("Strong English, mid-size.", "മികച്ച ഇംഗ്ലീഷ്, ഇടത്തരം വലിപ്പം.");
  L.add("Switching from another expense app? Pick its screenshots or a PDF export and Hisab reads the entries on this phone. Nothing is uploaded anywhere. You review every entry before anything is saved.", "മറ്റൊരു ചെലവ് ആപ്പിൽ നിന്ന് മാറുന്നുണ്ടോ? അതിന്റെ സ്ക്രീൻഷോട്ടുകളോ PDF എക്സ്പോർട്ടോ തിരഞ്ഞെടുക്കുക, ഹിസാബ് എൻട്രികൾ ഈ ഫോണിൽ വായിക്കും. എങ്ങോട്ടും അപ്ലോഡ് ചെയ്യുന്നില്ല. സേവ് ചെയ്യുന്നതിന് മുമ്പ് ഓരോ എൻട്രിയും നിങ്ങൾ പരിശോധിക്കും.");
  L.add("Tap Allow and Hisab reads your phone's memory, processor, graphics chip and free storage to mark each model. It reads only what Android shows any app, on this phone only, and sends nothing.", "Allow ടാപ്പ് ചെയ്യുക, ഓരോ മോഡലും അടയാളപ്പെടുത്താൻ ഹിസാബ് നിങ്ങളുടെ ഫോണിന്റെ മെമ്മറി, പ്രോസസർ, ഗ്രാഫിക്സ് ചിപ്പ്, ലഭ്യമായ സ്റ്റോറേജ് എന്നിവ വായിക്കും. Android ഏത് ആപ്പിനും കാണിക്കുന്നത് മാത്രം, ഈ ഫോണിൽ മാത്രം വായിക്കും, ഒന്നും അയക്കുന്നില്ല.");
  L.add("Tap an app to change how it is read. The package names are written from memory and may not match every phone. If an app is missing, add it by package name.", "എങ്ങനെ വായിക്കണം എന്ന് മാറ്റാൻ ഒരു ആപ്പ് ടാപ്പ് ചെയ്യുക. പാക്കേജ് പേരുകൾ ഓർമ്മയിൽ നിന്ന് എഴുതിയതാണ്, എല്ലാ ഫോണുകളിലും ഒത്തുപോകണമെന്നില്ല. ഒരു ആപ്പ് കാണുന്നില്ലെങ്കിൽ പാക്കേജ് പേര് ഉപയോഗിച്ച് ചേർക്കുക.");
  L.add("The log keeps the amount, the name and the result. It never keeps the words of the alert.", "ലോഗ് തുക, പേര്, ഫലം എന്നിവ സൂക്ഷിക്കും. അലേർട്ടിന്റെ വാക്കുകൾ ഒരിക്കലും സൂക്ഷിക്കില്ല.");
  L.add("This month", "ഈ മാസം");
  L.add("This year", "ഈ വർഷം");
  L.add("Top notes", "പ്രധാന കുറിപ്പുകൾ");
  L.add("Try a notification text", "ഒരു നോട്ടിഫിക്കേഷൻ ടെക്സ്റ്റ് പരീക്ഷിക്കുക");
  L.add("Version, share Hisab", "പതിപ്പ്, ഹിസാബ് പങ്കിടുക");
  L.add("Vibration and reduce motion", "വൈബ്രേഷനും ചലനം കുറയ്ക്കലും");
  L.add("WHO'S IN (BESIDES YOU)", "ആരൊക്കെ ഉണ്ട് (നിങ്ങളെ കൂടാതെ)");
  L.add("Waiting for you", "നിങ്ങൾക്കായി കാത്തിരിക്കുന്നു");
  L.add("Waiting, log, added", "കാത്തിരിക്കുന്നു, ലോഗ്, ചേർത്തു");
  L.add("WhatsApp opens the chat with the message written; Android does not allow apps to send WhatsApp messages automatically, so you press send there. SMS opens your messaging app the same way: nothing is sent until you press send there. Standard carrier SMS charges apply to SMS. Reminders go only to people who owe you right now, never about what you owe others.", "WhatsApp സന്ദേശം എഴുതി ചാറ്റ് തുറക്കും; Android ആപ്പുകളെ സ്വയം WhatsApp സന്ദേശം അയക്കാൻ അനുവദിക്കുന്നില്ല, അതിനാൽ അവിടെ നിങ്ങൾ send അമർത്തണം. SMS ഉം അതുപോലെ നിങ്ങളുടെ സന്ദേശ ആപ്പ് തുറക്കും; അവിടെ send അമർത്തുന്നതുവരെ ഒന്നും അയക്കില്ല. SMS-ന് കാരിയർ ചാർജ് ബാധകമാണ്. നിങ്ങൾക്ക് കിട്ടാനുള്ളവർക്ക് മാത്രമാണ് ഓർമ്മപ്പെടുത്തൽ പോകുന്നത്.");
  L.add("When a payment is found", "ഒരു പേയ്മെന്റ് കണ്ടെത്തുമ്പോൾ");
  L.add("Where it went", "എവിടെ പോയി");
  L.add("Which models for how much memory", "ഏത് മെമ്മറിക്ക് ഏത് മോഡലുകൾ");
  L.add("With this on, Hisab looks at the text of every alert on this phone, in memory only, to find UPI payments. Alerts that are not UPI payments are dropped at once. Messaging and email apps are skipped. Turn it off to read only the apps in the list.", "ഇത് ഓണായിരിക്കുമ്പോൾ, UPI പേയ്മെന്റുകൾ കണ്ടെത്താൻ ഈ ഫോണിലെ എല്ലാ അലേർട്ടുകളുടെയും ടെക്സ്റ്റ് ഹിസാബ് മെമ്മറിയിൽ മാത്രം നോക്കും. UPI പേയ്മെന്റല്ലാത്ത അലേർട്ടുകൾ ഉടൻ ഒഴിവാക്കും. മെസേജിംഗ്, ഇമെയിൽ ആപ്പുകൾ ഒഴിവാക്കും. ലിസ്റ്റിലുള്ള ആപ്പുകൾ മാത്രം വായിക്കാൻ ഇത് ഓഫ് ചെയ്യുക.");
  L.add("Words to ignore", "അവഗണിക്കേണ്ട വാക്കുകൾ");
  L.add("You spend the most on Mondays.", "ഏറ്റവും കൂടുതൽ ചെലവ് തിങ്കളാഴ്ചകളിലാണ്.");
  L.add("You spend the most on Sundays.", "ഏറ്റവും കൂടുതൽ ചെലവ് ഞായറാഴ്ചകളിലാണ്.");
  L.add("You spend the most on Tuesdays.", "ഏറ്റവും കൂടുതൽ ചെലവ് ചൊവ്വാഴ്ചകളിലാണ്.");
  L.add("You spend the most on Thursdays.", "ഏറ്റവും കൂടുതൽ ചെലവ് വ്യാഴാഴ്ചകളിലാണ്.");
  L.add("You spend the most on Fridays.", "ഏറ്റവും കൂടുതൽ ചെലവ് വെള്ളിയാഴ്ചകളിലാണ്.");
  L.add("You spend the most on Saturdays.", "ഏറ്റവും കൂടുതൽ ചെലവ് ശനിയാഴ്ചകളിലാണ്.");
  L.add("Your entries stay on this phone. If you want, Hisab can also keep a private backup in the hidden app folder of your own Google Drive, so a new phone can restore everything.", "നിങ്ങളുടെ എൻട്രികൾ ഈ ഫോണിൽ തന്നെ നിൽക്കും. വേണമെങ്കിൽ, നിങ്ങളുടെ സ്വന്തം Google Drive-ന്റെ മറഞ്ഞ ആപ്പ് ഫോൾഡറിൽ ഹിസാബ് ഒരു സ്വകാര്യ ബാക്കപ്പ് സൂക്ഷിക്കാം, പുതിയ ഫോണിൽ എല്ലാം പുനഃസ്ഥാപിക്കാം.");
  L.add("Your own formats", "നിങ്ങളുടെ സ്വന്തം ഫോർമാറ്റുകൾ");
  L.add("owes you", "നിങ്ങൾക്ക് കടപ്പെട്ടിരിക്കുന്നു");
  L.add("Add entry", "എൻട്രി ചേർക്കുക");
  L.add("Add typed entry", "ടൈപ്പ് ചെയ്ത എൻട്രി ചേർക്കുക");
  L.add("Back", "പിന്നോട്ട്");
  L.add("Calendar view", "കലണ്ടർ കാഴ്ച");
  L.add("More filters", "കൂടുതൽ ഫിൽട്ടറുകൾ");
  L.add("Next month", "അടുത്ത മാസം");
  L.add("Previous month", "മുൻ മാസം");
  L.add("Say it", "പറയുക");
  L.add("Send", "അയക്കുക");
  L.add("Switch profile", "പ്രൊഫൈൽ മാറ്റുക");
  L.add("Wallpaper", "വാൾപേപ്പർ");
  L.add("Hisab AI. Ask about your money. Runs on this phone.", "ഹിസാബ് AI. നിങ്ങളുടെ പണത്തെക്കുറിച്ച് ചോദിക്കുക. ഈ ഫോണിൽ പ്രവർത്തിക്കുന്നു.");
  L.add("16 GB phones only. Very slow on a phone.", "16 GB ഫോണുകൾക്ക് മാത്രം. ഫോണിൽ വളരെ സാവധാനം.");
  L.add("A file someone else can import, tags included", "മറ്റൊരാൾക്ക് ഇമ്പോർട്ട് ചെയ്യാവുന്ന ഫയൽ, ടാഗുകൾ സഹിതം");
  L.add("A small program that runs the model on this phone (llama.cpp, MIT licence). It is downloaded once from Hisab's GitHub release, checked against its SHA-256, and kept in Hisab's private storage. Nothing about you is sent.", "ഈ ഫോണിൽ മോഡൽ പ്രവർത്തിപ്പിക്കുന്ന ചെറിയ പ്രോഗ്രാം (llama.cpp, MIT ലൈസൻസ്). ഹിസാബിന്റെ GitHub റിലീസിൽ നിന്ന് ഒരിക്കൽ ഡൗൺലോഡ് ചെയ്യുന്നു, SHA-256 ഉപയോഗിച്ച് പരിശോധിക്കുന്നു, ഹിസാബിന്റെ സ്വകാര്യ സ്റ്റോറേജിൽ സൂക്ഷിക്കുന്നു. നിങ്ങളെക്കുറിച്ച് ഒന്നും അയക്കുന്നില്ല.");
  L.add("A spreadsheet of your entries to share or save", "പങ്കിടാനോ സൂക്ഷിക്കാനോ ഉള്ള നിങ്ങളുടെ എൻട്രികളുടെ സ്പ്രെഡ്ഷീറ്റ്");
  L.add("Accounts and dues", "അക്കൗണ്ടുകളും കടങ്ങളും");
  L.add("Accounts, categories, budgets, goals", "അക്കൗണ്ടുകൾ, വിഭാഗങ്ങൾ, ബജറ്റുകൾ, ലക്ഷ്യങ്ങൾ");
  L.add("Add", "ചേർക്കുക");
  L.add("Add an app by package name", "പാക്കേജ് പേര് ഉപയോഗിച്ച് ആപ്പ് ചേർക്കുക");
  L.add("Add entries to", "ഇതിലേക്ക് എൻട്രികൾ ചേർക്കുക");
  L.add("Add it for me", "എനിക്കായി അത് ചേർക്കുക");
  L.add("Add payments I make as expenses", "ഞാൻ നടത്തുന്ന പേയ്മെന്റുകൾ ചെലവുകളായി ചേർക്കുക");
  L.add("Alert wording differs by app and version. The formats here are written from examples and are not checked on every phone. If an alert is missed, add the entry by hand. Entries from alerts go only to the account you chose.", "അലേർട്ടിന്റെ എഴുത്ത് ആപ്പിനും പതിപ്പിനും അനുസരിച്ച് മാറും. ഇവിടെയുള്ള ഫോർമാറ്റുകൾ ഉദാഹരണങ്ങളിൽ നിന്ന് എഴുതിയതാണ്, എല്ലാ ഫോണുകളിലും പരിശോധിച്ചിട്ടില്ല. അലേർട്ട് വന്നില്ലെങ്കിൽ എൻട്രി കൈകൊണ്ട് ചേർക്കുക. അലേർട്ടിൽ നിന്നുള്ള എൻട്രികൾ നിങ്ങൾ തിരഞ്ഞെടുത്ത അക്കൗണ്ടിൽ മാത്രം പോകും.");
  L.add("All day", "ഒരു ദിവസം മുഴുവൻ");
  L.add("All time", "എല്ലാ കാലവും");
  L.add("Also add money received as income", "ലഭിച്ച പണം വരുമാനമായും ചേർക്കുക");
  L.add("Android needs SMS permission, and the phone's battery saver or a stopped app can delay or block background delivery. Messages received while that happened are caught up by Scan last 30 days or on next open.", "Android-ന് SMS അനുമതി വേണം; ഫോണിന്റെ ബാറ്ററി സേവർ അല്ലെങ്കിൽ നിർത്തിയ ആപ്പ് പിന്നണിയിൽ സന്ദേശം എത്തുന്നത് വൈകിക്കുകയോ തടയുകയോ ചെയ്യാം. അപ്പോൾ ലഭിച്ച സന്ദേശങ്ങൾ Scan last 30 days ഉപയോഗിച്ചോ അടുത്ത തവണ തുറക്കുമ്പോഴോ കണ്ടെത്തും.");
  L.add("Android notification access: off", "Android നോട്ടിഫിക്കേഷൻ ആക്സസ്: ഓഫ്");
  L.add("Apps", "ആപ്പുകൾ");
  L.add("Ask Hisab", "ഹിസാബിനോട് ചോദിക്കുക");
  L.add("Ask Hisab...", "ഹിസാബിനോട് ചോദിക്കുക...");
  L.add("Ask about your money, add entries by chat", "നിങ്ങളുടെ പണത്തെക്കുറിച്ച് ചോദിക്കുക, ചാറ്റിലൂടെ എൻട്രികൾ ചേർക്കുക");
  L.add("Auto", "സ്വയം");
  L.add("Automatic reminders are off.", "സ്വയമേവയുള്ള ഓർമ്മപ്പെടുത്തലുകൾ ഓഫാണ്.");
  L.add("Background", "പിന്നണി");
  L.add("Backup, export, import, trash bin", "ബാക്കപ്പ്, എക്സ്പോർട്ട്, ഇമ്പോർട്ട്, ട്രാഷ് ബിൻ");
  L.add("Bank messages are read on this phone only and are never sent, uploaded or used for ads. Unknown senders, OTPs and ambiguous formats are ignored. Coverage is not guaranteed for every Indian bank. A forged sender is possible: always verify in your bank app.", "ബാങ്ക് സന്ദേശങ്ങൾ ഈ ഫോണിൽ മാത്രം വായിക്കുന്നു; അയക്കുകയോ അപ്ലോഡ് ചെയ്യുകയോ പരസ്യത്തിന് ഉപയോഗിക്കുകയോ ഇല്ല. അപരിചിതരായ അയക്കാർ, OTP-കൾ, വ്യക്തമല്ലാത്ത ഫോർമാറ്റുകൾ എന്നിവ അവഗണിക്കുന്നു. എല്ലാ ഇന്ത്യൻ ബാങ്കുകൾക്കും ഇത് ഉറപ്പല്ല. വ്യാജ അയക്കാർ സാധ്യമാണ്: എപ്പോഴും നിങ്ങളുടെ ബാങ്ക് ആപ്പിൽ പരിശോധിക്കുക.");
  L.add("Better understanding of messy sentences.", "കുഴഞ്ഞ വാക്യങ്ങൾ നന്നായി മനസ്സിലാക്കാൻ.");
  L.add("Bring entries in from a file", "ഫയലിൽ നിന്ന് എൻട്രികൾ കൊണ്ടുവരിക");
  L.add("Bring in entries shared with you", "നിങ്ങളുമായി പങ്കിട്ട എൻട്രികൾ കൊണ്ടുവരിക");
  L.add("Busiest days", "ഏറ്റവും തിരക്കുള്ള ദിവസങ്ങൾ");
  L.add("By category", "വിഭാഗം അനുസരിച്ച്");
  L.add("Cash or digital", "ക്യാഷ് അല്ലെങ്കിൽ ഡിജിറ്റൽ");
  L.add("Category rules", "വിഭാഗ നിയമങ്ങൾ");
  L.add("Chat with a model on this phone", "ഈ ഫോണിലെ മോഡലുമായി ചാറ്റ് ചെയ്യുക");
  L.add("Choose an account", "ഒരു അക്കൗണ്ട് തിരഞ്ഞെടുക്കുക");
  L.add("Choose the colour of each slice", "ഓരോ കഷണത്തിന്റെയും നിറം തിരഞ്ഞെടുക്കുക");
  L.add("Clear UPI alert data", "UPI അലേർട്ട് ഡാറ്റ മായ്ക്കുക");
  L.add("Clear writing. Uses more memory than its size suggests.", "വ്യക്തമായ എഴുത്ത്. വലിപ്പം സൂചിപ്പിക്കുന്നതിലും കൂടുതൽ മെമ്മറി ഉപയോഗിക്കും.");
  L.add("Colour theme", "നിറ തീം");
  L.add("Colours, font, text size, home", "നിറങ്ങൾ, ഫോണ്ട്, അക്ഷര വലിപ്പം, ഹോം");
  L.add("Daily check, money due", "ദിനചെക്ക്, കിട്ടാനുള്ള പണം");
  L.add("Default", "സ്ഥിരസ്ഥിതി");
  L.add("Download, delete, phone check", "ഡൗൺലോഡ്, ഡിലീറ്റ്, ഫോൺ പരിശോധന");
  L.add("Engine details, threads, speed test", "എൻജിൻ വിവരങ്ങൾ, ത്രെഡുകൾ, സ്പീഡ് ടെസ്റ്റ്");
  L.add("Engine: llama.cpp (MIT licence, ggml authors). A phone can also download the models of the smaller tiers. A 4 GB phone: the first tier only. Below 4 GB, nothing is advised.", "എൻജിൻ: llama.cpp (MIT ലൈസൻസ്, ggml രചയിതാക്കൾ). ചെറിയ ടയറുകളുടെ മോഡലുകളും ഫോണിന് ഡൗൺലോഡ് ചെയ്യാം. 4 GB ഫോൺ: ആദ്യ ടയർ മാത്രം. 4 GB-യിൽ താഴെ: ഒന്നും ശുപാർശ ചെയ്യുന്നില്ല.");
  L.add("Entries, accounts, categories, people, budgets, goals, repeats", "എൻട്രികൾ, അക്കൗണ്ടുകൾ, വിഭാഗങ്ങൾ, ആളുകൾ, ബജറ്റുകൾ, ലക്ഷ്യങ്ങൾ, ആവർത്തനങ്ങൾ");
  L.add("Everyone", "എല്ലാവരും");
  L.add("Everything you have noted", "നിങ്ങൾ കുറിച്ച എല്ലാം");
  L.add("Export everything (CSV)", "എല്ലാം എക്സ്പോർട്ട് ചെയ്യുക (CSV)");
  L.add("FOR PHONES WITH 4 GB MEMORY OR MORE", "4 GB മെമ്മറിയോ അതിൽ കൂടുതലോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("FOR PHONES WITH 6 GB MEMORY OR MORE", "6 GB മെമ്മറിയോ അതിൽ കൂടുതലോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("FOR PHONES WITH 8 GB MEMORY OR MORE", "8 GB മെമ്മറിയോ അതിൽ കൂടുതലോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("FOR PHONES WITH 12 GB MEMORY OR MORE", "12 GB മെമ്മറിയോ അതിൽ കൂടുതലോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("FOR PHONES WITH 16 GB MEMORY OR MORE", "16 GB മെമ്മറിയോ അതിൽ കൂടുതലോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("File Others entries by their words", "Others എൻട്രികൾ അവയുടെ വാക്കുകൾ അനുസരിച്ച് ഫയൽ ചെയ്യുക");
  L.add("For an alert Hisab does not read, write it with {amount} and {who} in place of the number and the name. Example: Paid {amount} to {who}", "ഹിസാബ് വായിക്കാത്ത അലേർട്ടിന്, സംഖ്യയ്ക്കും പേരിനും പകരം {amount}, {who} ഉപയോഗിച്ച് എഴുതുക. ഉദാഹരണം: Paid {amount} to {who}");
  L.add("Glass", "ഗ്ലാസ്");
  L.add("Good balance for most phones.", "മിക്ക ഫോണുകൾക്കും നല്ല സന്തുലനം.");
  L.add("Google Drive backup", "Google Drive ബാക്കപ്പ്");
  L.add("High-end phones. Heavy.", "ഉയർന്ന നിലവാരമുള്ള ഫോണുകൾ. ഭാരം കൂടിയത്.");
  L.add("High-end phones. Slow on most.", "ഉയർന്ന നിലവാരമുള്ള ഫോണുകൾ. മിക്കവയിലും സാവധാനം.");
  L.add("Default. Best Malayalam of the small text models.", "സ്ഥിരസ്ഥിതി. ചെറിയ ടെക്സ്റ്റ് മോഡലുകളിൽ മികച്ച മലയാളം.");
  L.add("More capable. Needs more memory.", "കൂടുതൽ കഴിവ്. കൂടുതൽ മെമ്മറി വേണം.");
  L.add("Safe English fallback. Its Malayalam is weak.", "ഇംഗ്ലീഷിന് സുരക്ഷിതം. മലയാളം ദുർബലമാണ്.");
  L.add("4 GB: Qwen3.5 0.8B\n6 GB: Qwen3.5 2B, Qwen2.5 1.5B, MiniCPM-V 4.7-1B", "4 GB മെമ്മറി: Qwen3.5 0.8B\n6 GB മെമ്മറി: Qwen3.5 2B, Qwen2.5 1.5B, MiniCPM-V 4.7-1B");
  L.add("Text only in this build. Vision needs an engine that can take an image.", "ഈ ബിൽഡിൽ വാചകം മാത്രം. ചിത്രം സ്വീകരിക്കുന്ന എൻജിൻ വേണം കാഴ്ചയ്ക്ക്.");
  L.add("Hisab brain (offline helper for chat)", "ഹിസാബ് ബ്രെയിൻ (ചാറ്റിനുള്ള ഓഫ്‌ലൈൻ സഹായി)");
  L.add("Hisab can read payment alerts from your UPI apps and add them as entries. This is off until you switch it on. Only the apps you allow are read. The alert text is read on this phone, used once to make the entry and then dropped. Nothing is stored except the entry, and nothing is sent anywhere.", "നിങ്ങളുടെ UPI ആപ്പുകളിലെ പേയ്മെന്റ് അലേർട്ടുകൾ ഹിസാബിന് വായിച്ച് എൻട്രികളായി ചേർക്കാം. നിങ്ങൾ ഓൺ ചെയ്യുന്നതുവരെ ഇത് ഓഫാണ്. നിങ്ങൾ അനുവദിക്കുന്ന ആപ്പുകൾ മാത്രം വായിക്കും. അലേർട്ട് ടെക്സ്റ്റ് ഈ ഫോണിൽ വായിച്ച്, എൻട്രി ഉണ്ടാക്കാൻ ഒരു തവണ ഉപയോഗിച്ച് നീക്കം ചെയ്യും. എൻട്രി മാത്രമാണ് സൂക്ഷിക്കുന്നത്, എങ്ങോട്ടും അയക്കുന്നില്ല.");
  L.add("If a notification only says Protected message, your phone's app lock is hiding the amount, and Hisab cannot read it. Turn off hide notification content for your bank app, or use bank SMS. Banks send an SMS to the payer. For money received, many send one only for larger credits, so small credits may need a manual entry.", "ഒരു നോട്ടിഫിക്കേഷൻ Protected message മാത്രം കാണിച്ചാൽ, ഫോണിന്റെ ആപ്പ് ലോക്ക് തുക മറയ്ക്കുകയാണ്, ഹിസാബിന് അത് വായിക്കാനാവില്ല. നിങ്ങളുടെ ബാങ്ക് ആപ്പിനുള്ള hide notification content ഓഫ് ചെയ്യുക, അല്ലെങ്കിൽ ബാങ്ക് SMS ഉപയോഗിക്കുക. ബാങ്കുകൾ പണം നൽകുന്നയാൾക്ക് SMS അയക്കുന്നു. പണം ലഭിക്കുമ്പോൾ വലിയ തുകകൾക്ക് മാത്രം അയക്കുന്നവരുണ്ട്, ചെറിയ തുകകൾ കൈകൊണ്ട് ചേർക്കേണ്ടിവരാം.");
  L.add("If the name has the word, the entry goes to that category.", "പേരിൽ ആ വാക്ക് ഉണ്ടെങ്കിൽ എൻട്രി ആ വിഭാഗത്തിൽ പോകും.");
  L.add("Import a shared ledger", "പങ്കിട്ട ലെഡ്ജർ ഇമ്പോർട്ട് ചെയ്യുക");
  L.add("Internet", "ഇന്റർനെറ്റ്");
  L.add("Items and GST read on this phone", "ഇനങ്ങളും GST-യും ഈ ഫോണിൽ വായിക്കുന്നു");
  L.add("KEPT THIS MONTH", "ഈ മാസം സൂക്ഷിച്ചത്");
  L.add("Keep a short log of what was read", "വായിച്ചതിന്റെ ചെറിയ ലോഗ് സൂക്ഷിക്കുക");
  L.add("Kept", "സൂക്ഷിച്ചു");
  L.add("Language and privacy", "ഭാഷയും സ്വകാര്യതയും");
  L.add("Lent and borrowed", "കൊടുത്തതും വാങ്ങിയതും");
  L.add("Live and automatic", "തത്സമയവും സ്വയമേവയും");
  L.add("Minimum, words, categories, formats", "കുറഞ്ഞ തുക, വാക്കുകൾ, വിഭാഗങ്ങൾ, ഫോർമാറ്റുകൾ");
  L.add("Misc", "മറ്റുള്ളവ");
  L.add("Model, read and write, history, speed", "മോഡൽ, വായനയും എഴുത്തും, ചരിത്രം, വേഗത");
  L.add("Models come straight from huggingface.co to this phone, are checked against their published SHA-256, and stay on this phone. Hisab never sends your entries anywhere. Hisab itself is about 10 MB.", "മോഡലുകൾ huggingface.co-യിൽ നിന്ന് നേരിട്ട് ഈ ഫോണിലേക്ക് വരുന്നു, അവയുടെ പ്രസിദ്ധീകരിച്ച SHA-256 ഉപയോഗിച്ച് പരിശോധിക്കുന്നു, ഈ ഫോണിൽ തന്നെ നിൽക്കുന്നു. ഹിസാബ് നിങ്ങളുടെ എൻട്രികൾ എങ്ങോട്ടും അയക്കുന്നില്ല. ഹിസാബിന്റെ വലിപ്പം ഏകദേശം 10 MB.");
  L.add("Monthly or all-time, with charts", "മാസാന്തരമോ എല്ലാ കാലവുമോ, ചാർട്ടുകളോടെ");
  L.add("Months, totals, compare", "മാസങ്ങൾ, ആകെത്തുക, താരതമ്യം");
  L.add("Move", "മാറ്റുക");
  L.add("Moves", "മാറ്റങ്ങൾ");
  L.add("Movie", "സിനിമ");
  L.add("No minimum", "കുറഞ്ഞ പരിധിയില്ല");
  L.add("Nothing is waiting.", "കാത്തിരിക്കുന്നതായി ഒന്നുമില്ല.");
  L.add("Off", "ഓഫ്");
  L.add("On · Same as main setting", "ഓൺ · പ്രധാന ക്രമീകരണം പോലെ");
  L.add("Once a day Hisab checks who still owes you and reminds each person at most once every few days. Only people with a phone number are included. Nothing runs in the background otherwise.", "ദിവസത്തിൽ ഒരിക്കൽ നിങ്ങൾക്ക് കിട്ടാനുള്ളത് ഹിസാബ് പരിശോധിക്കും, ഓരോ വ്യക്തിക്കും കുറഞ്ഞത് കുറച്ച് ദിവസത്തിൽ ഒരിക്കൽ ഓർമ്മപ്പെടുത്തും. ഫോൺ നമ്പർ ഉള്ളവരെ മാത്രം ഉൾപ്പെടുത്തും. അല്ലാതെ പിന്നണിയിൽ ഒന്നും പ്രവർത്തിക്കുന്നില്ല.");
  L.add("Optional. Off until you switch it on", "നിർബന്ധമല്ല. ഓൺ ചെയ്യുന്നതുവരെ ഓഫ്");
  L.add("Pie colours", "പൈ നിറങ്ങൾ");
  L.add("Re-check Others", "Others വീണ്ടും പരിശോധിക്കുക");
  L.add("Read another app's exports on this phone", "ഈ ഫോണിൽ മറ്റൊരു ആപ്പിന്റെ എക്സ്പോർട്ടുകൾ വായിക്കുക");
  L.add("Read any app that shows a UPI payment", "UPI പേയ്മെന്റ് കാണിക്കുന്ന ഏത് ആപ്പും വായിക്കുക");
  L.add("Read from the account each entry uses - UPI itself is not tracked.", "ഓരോ എൻട്രിയും ഉപയോഗിക്കുന്ന അക്കൗണ്ടിൽ നിന്ന് വായിക്കുക - UPI തന്നെ ട്രാക്ക് ചെയ്യുന്നില്ല.");
  L.add("Read only between", "ഇതിനിടയിൽ മാത്രം വായിക്കുക");
  L.add("Read out", "വായിച്ചു കേൾപ്പിക്കുക");
  L.add("Read out today", "ഇന്നത്തേത് വായിച്ചു കേൾപ്പിക്കുക");
  L.add("Recommend the app and how to install it", "ആപ്പ് നിർദ്ദേശിക്കുകയും ഇൻസ്റ്റാൾ ചെയ്യുന്ന വിധവും");
  L.add("Reminders", "ഓർമ്മപ്പെടുത്തലുകൾ");
  L.add("Review", "പരിശോധിക്കുക");
  L.add("Rules", "നിയമങ്ങൾ");
  L.add("Read UPI payment alerts", "UPI പേയ്മെന്റ് അലേർട്ടുകൾ വായിക്കുക");
  L.add("Ask me first", "ആദ്യം എന്നോട് ചോദിക്കുക");
  L.add("Below your minimum", "നിങ്ങളുടെ കുറഞ്ഞ പരിധിക്ക് താഴെ");
  L.add("Not read as a payment", "പേയ്മെന്റായി വായിച്ചിട്ടില്ല");
  L.add("Allow notification access?", "നോട്ടിഫിക്കേഷൻ ആക്സസ് അനുവദിക്കണോ?");
  L.add("No UPI app found on this phone", "ഈ ഫോണിൽ UPI ആപ്പ് കണ്ടെത്തിയില്ല");
  L.add("Hisab does not handle payments. Your UPI app does.", "ഹിസാബ് പേയ്മെന്റുകൾ കൈകാര്യം ചെയ്യുന്നില്ല. നിങ്ങളുടെ UPI ആപ്പാണ് ചെയ്യുന്നത്.");
  L.add("Hisab is free and stays free. If it helps you, you can buy the developer a coffee. This is optional and changes nothing in the app.", "ഹിസാബ് സൗജന്യമാണ്, സൗജന്യമായി തുടരും. ഇത് നിങ്ങൾക്ക് ഉപകരിക്കുന്നെങ്കിൽ ഡെവലപ്പർക്ക് ഒരു കാപ്പി വാങ്ങാം. ഇത് നിർബന്ധമല്ല, ആപ്പിൽ ഒന്നും മാറ്റില്ല.");
  L.add("Search entries...", "എൻട്രികൾ തിരയുക...");
  L.add("No spending in these 7 days", "ഈ 7 ദിവസങ്ങളിൽ ചെലവൊന്നുമില്ല");
  L.add("Digital", "ഡിജിറ്റൽ");
  L.add("Digital covers bank, card and wallet. Read from the account each entry uses - UPI itself is not tracked.", "ഡിജിറ്റൽ എന്നതിൽ ബാങ്ക്, കാർഡ്, വാലറ്റ് എന്നിവ ഉൾപ്പെടുന്നു. ഓരോ എൻട്രിയും ഏത് അക്കൗണ്ടിൽ നിന്നാണോ എടുത്തത് അതിൽ നിന്നാണ് കണക്കാക്കുന്നത് - UPI നേരിട്ട് ട്രാക്ക് ചെയ്യുന്നില്ല.");
  L.add("Darker days are where you spent more. Tap a day.", "കടും നിറമുള്ള ദിവസങ്ങളിൽ ചെലവ് കൂടുതൽ. ഒരു ദിവസം തൊടുക.");
  L.add("Brighter days are where you spent more. Tap a day.", "തെളിഞ്ഞ നിറമുള്ള ദിവസങ്ങളിൽ ചെലവ് കൂടുതൽ. ഒരു ദിവസം തൊടുക.");

  L.add("On-device reader", "ഈ ഫോണിൽ വായിക്കുന്നത്");
  L.add("Show details", "വിവരങ്ങൾ കാണിക്കുക");
  L.add("My money", "എന്റെ പണം");
  L.add("Items and GST", "ഇനങ്ങളും GST-യും");
  L.add("General chat", "പൊതു സംഭാഷണം");
  L.add("Talk about anything else. Your entries stay out of it.", "മറ്റെന്തിനെക്കുറിച്ചും സംസാരിക്കാം. നിങ്ങളുടെ എൻട്രികൾ ഇതിൽ വരുന്നില്ല.");
  L.add("Ask about your money, add an entry, scan a bill.", "നിങ്ങളുടെ പണത്തെക്കുറിച്ച് ചോദിക്കുക, എൻട്രി ചേർക്കുക, ബിൽ സ്കാൻ ചെയ്യുക.");
  L.add("Attach a photo", "ഫോട്ടോ ചേർക്കുക");
  L.add("Reading the photo...", "ഫോട്ടോ വായിക്കുന്നു...");
  L.add("No text found in that photo.", "ആ ഫോട്ടോയിൽ എഴുത്ത് കണ്ടെത്തിയില്ല.");
  L.add("Photo text added. Type your question, or just send.", "ഫോട്ടോയിലെ എഴുത്ത് ചേർത്തു. ചോദ്യം ടൈപ്പ് ചെയ്യുക, അല്ലെങ്കിൽ അയച്ചാൽ മതി.");
  L.add("The on-device reader is not downloaded yet.", "ഈ ഫോണിലെ വായനക്കാരൻ ഇപ്പോൾ ഡൗൺലോഡ് ചെയ്തിട്ടില്ല.");
  L.add("Photo ready: its text goes with your next message.", "ഫോട്ടോ തയ്യാർ: അതിലെ എഴുത്ത് അടുത്ത സന്ദേശത്തോടൊപ്പം പോകും.");
  L.add("Keep chat memory on this phone", "ചാറ്റ് മെമ്മറി ഈ ഫോണിൽ സൂക്ഷിക്കുക");
  L.add("Hide details", "വിവരങ്ങൾ മറയ്ക്കുക");
  L.add("Reasoning", "ചിന്തനം");
  L.add("The model thought out loud but did not answer. Ask again.", "മോഡൽ ചിന്തിച്ചെങ്കിലും ഉത്തരം നൽകിയില്ല. വീണ്ടും ചോദിക്കുക.");
  L.add("The answer was cut off.", "ഉത്തരം പൂർത്തിയായില്ല.");
  L.add("Download over mobile data?", "മൊബൈൽ ഡാറ്റയിൽ ഡൗൺലോഡ് ചെയ്യണോ?");
  L.add("Type an entry like tea 20, or download a model to ask questions", "ചായ 20 പോലെ ഒരു കണക്ക് ടൈപ്പ് ചെയ്യൂ, അല്ലെങ്കിൽ ചോദ്യങ്ങൾക്കായി ഒരു മോഡൽ ഡൗൺലോഡ് ചെയ്യൂ");
  L.add("Send, needs a model", "അയയ്ക്കുക, മോഡൽ വേണം");
  L.add("Weak: 12 or more characters is much better", "ദുർബലം: 12 അല്ലെങ്കിൽ അതിൽ കൂടുതൽ അക്ഷരങ്ങൾ നല്ലതാണ്");
  L.add("1 person who owes you has no number saved, so is not reminded. Add one in People to include them.", "നിങ്ങൾക്ക് കടപ്പെട്ട ഒരാളുടെ ഫോൺ നമ്പർ സൂക്ഷിച്ചിട്ടില്ല, അതിനാൽ ഓർമ്മപ്പെടുത്തൽ പോകുന്നില്ല. ആളുകൾ എന്നതിൽ നമ്പർ ചേർക്കൂ.");
  L.add("Reminders arrive as a daily notification that opens the chat or your messaging app with the message ready. Hisab never sends anything itself: you press send each time. Standard carrier SMS charges apply if you choose SMS. You can turn this off any time.", "ഓർമ്മപ്പെടുത്തലുകൾ ദിവസേന ഒരു നോട്ടിഫിക്കേഷനായി വരും, അത് സന്ദേശം എഴുതി ചാറ്റോ സന്ദേശ ആപ്പോ തുറക്കും. ഹിസാബ് സ്വയം ഒന്നും അയക്കില്ല: ഓരോ തവണയും നിങ്ങൾ send അമർത്തണം. SMS തിരഞ്ഞെടുത്താൽ കാരിയർ ചാർജ് ബാധകമാണ്. എപ്പോൾ വേണമെങ്കിലും ഓഫാക്കാം.");
  L.add("Strong password", "ശക്തമായ പാസ്‌വേഡ്");
  L.add("What the chips do", "ഈ ചിപ്പുകൾ എന്തിനാണ്");
  L.add("The smallest model that can answer questions about your money. One tap, it stays on this phone, and you can cancel while it downloads.", "നിങ്ങളുടെ പണത്തെക്കുറിച്ചുള്ള ചോദ്യങ്ങൾക്ക് ഉത്തരം നൽകാൻ കഴിയുന്ന ഏറ്റവും ചെറിയ മോഡൽ. ഒരു അമർത്തൽ, ഇത് ഈ ഫോണിൽ തന്നെ നിൽക്കും, ഡൗൺലോഡ് ചെയ്യുമ്പോൾ റദ്ദാക്കാം.");
  L.add("Other models", "മറ്റ് മോഡലുകൾ");
  L.add("All of these are far too small to trust with your ledger. None is a default and none is offered on the Ask Hisab setup card. Hisab Tiny runs on Hisab's own runtime and needs no engine; the other two run on the same engine as the main models.", "ഇവയെല്ലാം നിങ്ങളുടെ കണക്കുകൾ ഏൽപ്പിക്കാൻ വളരെ ചെറുതാണ്. ഇവയൊന്നും സ്വതവേയുള്ളതല്ല, ഹിസാബിനോട് ചോദിക്കുകയുടെ സെറ്റപ്പ് കാർഡിലും ഇവ നൽകുന്നില്ല. ഹിസാബ് ടിനി ഹിസാബിന്റെ സ്വന്തം റൺടൈമിൽ പ്രവർത്തിക്കുന്നു, എൻജിൻ വേണ്ട; മറ്റ് രണ്ടും പ്രധാന മോഡലുകളുടെ അതേ എൻജിനിലാണ്.");
  L.add("Experimental: tiny models, not for money questions", "പരീക്ഷണാടിസ്ഥാനം: ചെറിയ മോഡലുകൾ, പണത്തെക്കുറിച്ചുള്ള ചോദ്യങ്ങൾക്ക് ഇവ വിശ്വസിക്കരുത്");
  L.add("English only in practice. Measured on Hisab questions: 27 of 42 right in English, 1 of 14 in Malayalam, and it wrote digits where it was told to write words.", "പ്രായോഗികമായി ഇംഗ്ലീഷ് മാത്രം. ഹിസാബിന്റെ ചോദ്യങ്ങളിൽ അളന്നത്: ഇംഗ്ലീഷിൽ 42-ൽ 27 ശരി, മലയാളത്തിൽ 14-ൽ 1 മാത്രം, അക്കങ്ങൾ അക്ഷരത്തിൽ എഴുതാൻ പറഞ്ഞിടത്ത് അത് അക്കങ്ങളായി എഴുതി.");
  L.add("English only. Its own model card warns that it gets facts wrong, and it has not been measured on Hisab's questions at all.", "ഇംഗ്ലീഷ് മാത്രം. വസ്തുതകൾ തെറ്റിക്കാം എന്ന് അതിന്റെ മോഡൽ കാർഡ് തന്നെ മുന്നറിയിപ്പ് നൽകുന്നു, ഹിസാബിന്റെ ചോദ്യങ്ങളിൽ ഇത് ഒരിക്കലും അളന്നിട്ടില്ല.");
  L.add("These run on the same engine but are far too small to trust with your ledger. Neither is a default and neither is offered on the Ask Hisab setup card.", "ഇവ ഇതേ എൻജിനിൽ പ്രവർത്തിക്കും, പക്ഷേ നിങ്ങളുടെ കണക്കുകൾ ഏൽപ്പിക്കാൻ ഇവ വളരെ ചെറുതാണ്. ഇവയൊന്നും സ്വതവേയുള്ളതല്ല, ഹിസാബിനോട് ചോദിക്കുകയുടെ സെറ്റപ്പ് കാർഡിലും ഇവ നൽകുന്നില്ല.");
  L.add("This model cannot reliably answer money questions. Hisab's own answers still work without it.", "ഈ മോഡലിന് പണത്തെക്കുറിച്ചുള്ള ചോദ്യങ്ങൾ വിശ്വസനീയമായി ഉത്തരം നൽകാനാവില്ല. ഇത് ഇല്ലാതെയും ഹിസാബിന്റെ സ്വന്തം ഉത്തരങ്ങൾ പ്രവർത്തിക്കും.");
  L.add("Fair: add a number or a symbol", "മെച്ചപ്പെടുത്താം: ഒരു അക്കമോ ചിഹ്നമോ ചേർക്കൂ");
  L.add("This one needs a model on the phone. Choose and download a model, then send it again. Your words are kept in the box.", "ഇതിന് ഫോണിൽ ഒരു മോഡൽ വേണം. ഒരു മോഡൽ തിരഞ്ഞെടുത്ത് ഡൗൺലോഡ് ചെയ്തതിന് ശേഷം വീണ്ടും അയയ്ക്കൂ. നിങ്ങളുടെ വാക്കുകൾ ടൈപ്പ് ചെയ്തിടത്ത് തന്നെ ഉണ്ടാകും.");
  L.add("This backup was made by an older version of Hisab and is too large to open on this phone", "ഇത് ഹിസാബിന്റെ പഴയ പതിപ്പിൽ എടുത്ത ബാക്കപ്പാണ്. ഈ ഫോണിൽ തുറക്കാൻ ഇത് വളരെ വലുതാണ്.");
  L.add("Read something", "എന്തെങ്കിലും വായിക്കുക");
  L.add("Photo", "ഫോട്ടോ");
  L.add("File", "ഫയൽ");
  L.add("Reading the file...", "ഫയൽ വായിക്കുന്നു...");
  L.add("No text found in that file.", "ആ ഫയലിൽ എഴുത്ത് കണ്ടെത്തിയില്ല.");
  L.add("File text added. Type your question, or just send.", "ഫയലിലെ എഴുത്ത് ചേർത്തു. ചോദ്യം ടൈപ്പ് ചെയ്യൂ, അല്ലെങ്കിൽ അയച്ചേക്കൂ.");
  L.add("Ready: its text goes with your next message.", "തയ്യാർ: അതിലെ എഴുത്ത് അടുത്ത സന്ദേശത്തോടൊപ്പം പോകും.");
  L.add("Bill scan did not finish", "ബിൽ സ്കാൻ പൂർത്തിയായില്ല");
  L.add("the reader found no text on this photo", "ഈ ഫോട്ടോയിൽ എഴുത്ത് കണ്ടെത്തിയില്ല");
  L.add("the reader found no bill items", "ബിൽ ഇനങ്ങൾ കണ്ടെത്തിയില്ല");
  L.add("that photo could not be opened", "ആ ഫോട്ടോ തുറക്കാനായില്ല");
  L.add("the reader could not start on this phone", "ഈ ഫോണിൽ റീഡർ ആരംഭിച്ചില്ല");
  L.add("the reader failed on this photo", "ഈ ഫോട്ടോയിൽ റീഡർ പരാജയപ്പെട്ടു");
  L.add("the reader is not downloaded", "റീഡർ ഡൗൺലോഡ് ചെയ്തിട്ടില്ല");
  L.add("Lines the reader found", "റീഡർ കണ്ടെത്തിയ വരികൾ");
  L.add("Which reader runs", "ഏത് റീഡർ ഓടുന്നു");
  L.add("ML Kit first, PP-OCRv6 as the fallback", "ആദ്യം ML Kit, അല്ലെങ്കിൽ PP-OCRv6");
  L.add("PP-OCRv6 only in this build", "ഈ ബിൽഡിൽ PP-OCRv6 മാത്രം");
  L.add("See the last scan report", "അവസാന സ്കാനിന്റെ റിപ്പോർട്ട് കാണുക");
  L.add("What the reader did", "റീഡർ ചെയ്തത്");
  L.add("Last scan: no scan yet", "അവസാന സ്കാൻ: ഇതുവരെ സ്കാൻ ഇല്ല");

  L.add("Check for updates", "അപ്ഡേറ്റുകൾ പരിശോധിക്കുക");
  L.add("numbers not checked", "അക്കങ്ങൾ പരിശോധിച്ചിട്ടില്ല");
  L.add("Turn on rate lookups", "നിരക്ക് പരിശോധന ഓണാക്കുക");
  L.add("Exchange rates are off. Type the rate yourself, or turn lookups on below.", "വിനിമയ നിരക്ക് ഓഫാണ്. നിരക്ക് സ്വയം ടൈപ്പ് ചെയ്യുക, അല്ലെങ്കിൽ താഴെ നിരക്ക് പരിശോധന ഓണാക്കുക.");
  L.add("Restore a backup", "ബാക്കപ്പ് പുനഃസ്ഥാപിക്കുക");
  L.add("Start over with an empty ledger", "ശൂന്യമായ കണക്കിൽ പുതുതായി തുടങ്ങുക");
  L.add("Starting over keeps the old file on this phone, renamed, in case it can be opened later. Restoring a backup replaces what is in the app now.", "പുതുതായി തുടങ്ങുമ്പോൾ പഴയ ഫയൽ ഈ ഫോണിൽ മറ്റൊരു പേരിൽ സൂക്ഷിക്കും, പിന്നീട് തുറക്കാൻ കഴിഞ്ഞേക്കും. ബാക്കപ്പ് പുനഃസ്ഥാപിച്ചാൽ ഇപ്പോൾ ഉള്ളത് മാറ്റപ്പെടും.");
  L.add("From Hisab's GitHub releases", "ഹിസാബിന്റെ GitHub റിലീസുകളിൽ നിന്ന്");
  L.add("You spend the most on Wednesdays.", "ഏറ്റവും കൂടുതൽ ചെലവ് ബുധനാഴ്ചകളിലാണ്.");
  L.add("This build does not download the AI engine, because it runs native code Hisab would fetch from the internet. Hisab's built-in quick answers still work, and the full model chat is in the github build.", "ഈ ബിൽഡ് AI എൻജിൻ ഡൗൺലോഡ് ചെയ്യുന്നില്ല, കാരണം അത് ഹിസാബ് ഇന്റർനെറ്റിൽ നിന്ന് എടുക്കുന്ന നേറ്റീവ് കോഡ് പ്രവർത്തിപ്പിക്കുന്നു. ഹിസാബിന്റെ വേഗത്തിലുള്ള ഉത്തരങ്ങൾ ഇപ്പോഴും പ്രവർത്തിക്കും, പൂർണ്ണ മോഡൽ ചാറ്റ് github ബിൽഡിൽ ഉണ്ട്.");
  L.add("Intent model did not load: ", "ഇന്റന്റ് മോഡൽ ലോഡ് ചെയ്തില്ല: "); }
}
