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
  {"Days shaded darker had more spending\\. Deepest: " + AMT + " in one day\\.", "കൂടുതൽ കടും നിറമുള്ള ദിവസങ്ങളിൽ ചെലവ് കൂടുതലായിരുന്നു. ഏറ്റവും കൂടുതൽ: ഒരു ദിവസം $1."},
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
  L.add("Read UPI payment alerts", "UPI പേയ്മെന്റ് അലേർട്ടുകൾ വായിക്കുക");
  L.add("Ask me first", "ആദ്യം എന്നോട് ചോദിക്കുക");
  L.add("Below your minimum", "നിങ്ങളുടെ കുറഞ്ഞ പരിധിക്ക് താഴെ");
  L.add("Not read as a payment", "പേയ്മെന്റായി വായിച്ചിട്ടില്ല");
  L.add("Allow notification access?", "നോട്ടിഫിക്കേഷൻ ആക്സസ് അനുവദിക്കണോ?");
  L.add("No UPI app found on this phone", "ഈ ഫോണിൽ UPI ആപ്പ് കണ്ടെത്തിയില്ല");
  L.add("Hisab does not handle payments. Your UPI app does.", "ഹിസാബ് പേയ്മെന്റുകൾ കൈകാര്യം ചെയ്യുന്നില്ല. നിങ്ങളുടെ UPI ആപ്പാണ് ചെയ്യുന്നത്.");
  L.add("Hisab is free and stays free. If it helps you, you can buy the developer a coffee. This is optional and changes nothing in the app.", "ഹിസാബ് സൗജന്യമാണ്, സൗജന്യമായി തുടരും. ഇത് നിങ്ങൾക്ക് ഉപകരിക്കുന്നെങ്കിൽ ഡെവലപ്പർക്ക് ഒരു കാപ്പി വാങ്ങാം. ഇത് നിർബന്ധമല്ല, ആപ്പിൽ ഒന്നും മാറ്റില്ല.");
 }
}
