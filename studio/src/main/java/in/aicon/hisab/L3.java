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
  L.add("Each profile is a separate ledger on this phone. Entries, accounts and settings are not shared between them. Backups and exports cover the active profile only. Swipe up or down on the round picture on Home to move between profiles.", "ഓരോ പ്രൊഫൈലും ഈ ഫോണിലെ വേറെ കണക്കുപുസ്തകമാണ്. എൻട്രികളും അക്കൗണ്ടുകളും സെറ്റിംഗ്സും അവ തമ്മിൽ പങ്കിടില്ല. ബാക്കപ്പും എക്സ്പോർട്ടും നിലവിലെ പ്രൊഫൈലിന് മാത്രം. പ്രൊഫൈലുകൾ മാറാൻ ഹോമിലെ വൃത്താകൃതിയിലുള്ള ചിത്രത്തിൽ മുകളിലേക്കോ താഴേക്കോ സ്വൈപ്പ് ചെയ്യുക.");
  L.add("Re-check Others", "'മറ്റുള്ളവ' വീണ്ടും പരിശോധിക്കുക");
  L.add("File Others entries by their words", "വാക്കുകൾ നോക്കി 'മറ്റുള്ളവ' എൻട്രികൾ തരംതിരിക്കുക");
  L.add("Looks at expense entries filed under Others and moves the ones whose words clearly mean Food or another category. Nothing is deleted, and you can Undo for 24 hours.", "'മറ്റുള്ളവ'യിലുള്ള ചെലവ് എൻട്രികളുടെ വാക്കുകൾ നോക്കി, ഭക്ഷണം പോലുള്ള വിഭാഗം വ്യക്തമായവ അവിടേക്ക് മാറ്റുന്നു. ഒന്നും ഇല്ലാതാകില്ല, 24 മണിക്കൂർ വരെ Undo ചെയ്യാം.");
  L.add("Re-check Others?", "'മറ്റുള്ളവ' വീണ്ടും പരിശോധിക്കട്ടെ?");
  L.add("Entries filed under Others whose words clearly mean Food or another category are moved there. Nothing is deleted. You can Undo for 24 hours.", "വാക്കുകൾ ഭക്ഷണം പോലുള്ള വിഭാഗത്തെ വ്യക്തമായി സൂചിപ്പിക്കുന്ന 'മറ്റുള്ളവ' എൻട്രികൾ അവിടേക്ക് മാറ്റും. ഒന്നും ഇല്ലാതാകില്ല. 24 മണിക്കൂർ വരെ Undo ചെയ്യാം.");
  L.add("Re-check", "പരിശോധിക്കുക");
  L.add("Re-checking Others", "'മറ്റുള്ളവ' പരിശോധിക്കുന്നു");
  L.add("Nothing to move. No Others entry matched a category.", "മാറ്റാൻ ഒന്നുമില്ല. ഒരു 'മറ്റുള്ളവ' എൻട്രിയും ഒരു വിഭാഗവുമായി ചേർന്നില്ല.");
  L.add("PIN hint (optional)", "പിൻ സൂചന (ഓപ്ഷണൽ)");
  L.add("A hint only you understand. Never type the PIN.", "നിങ്ങൾക്ക് മാത്രം മനസ്സിലാകുന്ന ഒരു സൂചന. പിൻ ഒരിക്കലും ടൈപ്പ് ചെയ്യരുത്.");
  L.add("The hint was not saved. Keep it under 60 characters and leave the PIN out.", "സൂചന സൂക്ഷിച്ചില്ല. 60 അക്ഷരത്തിൽ കുറവാക്കി പിൻ ഒഴിവാക്കുക.");
  L.add("Show my PIN hint", "എന്റെ പിൻ സൂചന കാണിക്കുക");
  L.add("Hint: ", "സൂചന: ");
  L.add("Importing entries", "എൻട്രികൾ ചേർക്കുന്നു");
  L.add("Reading the file", "ഫയൽ വായിക്കുന്നു");
  L.add("Checking what is inside...", "ഉള്ളിൽ എന്താണെന്ന് നോക്കുന്നു...");
  L.add("Saving a safety copy first...", "ആദ്യം സുരക്ഷാ പകർപ്പ് സൂക്ഷിക്കുന്നു...");
  L.add("Working...", "പ്രവർത്തിക്കുന്നു...");
  L.add("Keep Hisab open. Your data is not changed if this stops.", "ഹിസാബ് തുറന്നു വെക്കുക. ഇത് നിന്നുപോയാൽ നിങ്ങളുടെ വിവരങ്ങൾ മാറില്ല.");
  L.add("That did not finish. Nothing was changed.", "ഇത് പൂർത്തിയായില്ല. ഒന്നും മാറ്റിയിട്ടില്ല.");
  L.add("Movie", "സിനിമ");
  L.add("Dinner out", "പുറത്തുനിന്നുള്ള അത്താഴം");
  L.add("Books", "പുസ്തകങ്ങൾ");
  L.add("Tea", "ചായ");
  L.add("Pharmacy", "ഫാർമസി");
  L.add("Petrol", "പെട്രോൾ");
  L.add("Metro card", "മെട്രോ കാർഡ്");
  L.add("Clothes", "വസ്ത്രങ്ങൾ");
  L.add("Lunch", "ഉച്ചഭക്ഷണം");
  L.add("Sample data loaded", "സാമ്പിൾ വിവരങ്ങൾ ചേർത്തു");
  L.add("Photos", "ഫോട്ടോകൾ");
  L.add("Entries", "എൻട്രികൾ");
  L.add("Size", "വലിപ്പം");
  L.add("A safety copy is kept for 24 hours, so you can undo this.", "24 മണിക്കൂർ നേരത്തേക്ക് ഒരു സുരക്ഷാ പകർപ്പ് സൂക്ഷിക്കും, അതിനാൽ ഇത് തിരികെ മാറ്റാം.");
  L.add("Could not save a safety copy, so nothing was changed.", "സുരക്ഷാ പകർപ്പ് സൂക്ഷിക്കാനായില്ല, അതിനാൽ ഒന്നും മാറ്റിയിട്ടില്ല.");
  L.add("Undo last import, clear or restore", "അവസാനത്തെ ഇറക്കുമതി, നീക്കൽ അല്ലെങ്കിൽ പുനഃസ്ഥാപിക്കൽ തിരികെ മാറ്റുക");
  L.add("Brings back your entries, people and settings as they were before. Available for 24 hours.", "നിങ്ങളുടെ എൻട്രികളും ആളുകളും ക്രമീകരണങ്ങളും മുമ്പത്തെ പടി തിരികെ കൊണ്ടുവരുന്നു. 24 മണിക്കൂർ ലഭ്യമാണ്.");
  L.add("Putting your data back...", "നിങ്ങളുടെ വിവരങ്ങൾ തിരികെ വയ്ക്കുന്നു...");
  L.add("Undone. Your data is back as it was.", "തിരികെ മാറ്റി. നിങ്ങളുടെ വിവരങ്ങൾ മുമ്പത്തെ പടി തിരിച്ചെത്തി.");
  L.add("Could not undo. Your current data was not changed.", "തിരികെ മാറ്റാനായില്ല. ഇപ്പോഴത്തെ വിവരങ്ങൾ മാറിയിട്ടില്ല.");
  L.add("Done. You can undo this for 24 hours.", "ചെയ്തു. 24 മണിക്കൂർ വരെ ഇത് തിരികെ മാറ്റാം.");
  L.add("Everything on this phone will be replaced by this Google Drive backup. Entries, people and settings can be undone for 24 hours. Attached photos cannot.", "ഈ ഫോണിലുള്ളതെല്ലാം ഈ Google Drive ബാക്കപ്പ് മാറ്റിവയ്ക്കും. എൻട്രികളും ആളുകളും ക്രമീകരണങ്ങളും 24 മണിക്കൂർ വരെ തിരികെ മാറ്റാം. ചേർത്ത ഫോട്ടോകൾ തിരികെ വരില്ല.");
  L.add("Hisab could not open your ledger. Your data was not changed. Close the app and try again.", "ഹിസാബിന് നിങ്ങളുടെ കണക്ക് തുറക്കാനായില്ല. നിങ്ങളുടെ വിവരങ്ങൾ മാറിയിട്ടില്ല. ആപ്പ് അടച്ച് വീണ്ടും ശ്രമിക്കുക.");
  L.add("16 GB phones only. Very slow on a phone.", "16 GB ഫോണുകൾക്ക് മാത്രം. ഫോണിൽ വളരെ പതുക്കെയാണ്.");
  L.add("Engine: llama.cpp (MIT licence, ggml authors). A phone can also download the models of the smaller tiers. A 4 GB phone: the first tier only. Below 4 GB, nothing is advised.", "എൻജിൻ: llama.cpp (MIT ലൈസൻസ്, ggml രചയിതാക്കൾ). ചെറിയ തട്ടിലെ മോഡലുകളും ഫോണിൽ ഡൗൺലോഡ് ചെയ്യാം. 4 GB ഫോണിന്: ആദ്യ തട്ട് മാത്രം. 4 GB-യിൽ താഴെയാണെങ്കിൽ ഒന്നും നിർദേശിക്കുന്നില്ല.");
  L.add("A downloaded model runs in Ask Hisab under \"All-model answers\" (needs the small AI engine, offered there). \"Hisab only answers\" never uses a model and answers only from your own data.", "ഡൗൺലോഡ് ചെയ്ത മോഡൽ ഹിസാബിനോട് ചോദിക്കുക എന്നതിലെ \"എല്ലാ മോഡൽ ഉത്തരങ്ങളും\" എന്നതിൽ പ്രവർത്തിക്കും (ചെറിയ AI എൻജിൻ വേണം, അവിടെ നൽകും). \"ഹിസാബ് മാത്രം ഉത്തരം\" ഒരിക്കലും മോഡൽ ഉപയോഗിക്കില്ല, നിങ്ങളുടെ സ്വന്തം ഡാറ്റയിൽ നിന്ന് മാത്രം ഉത്തരം നൽകും.");
  L.add("A file someone else can import, tags included", "മറ്റൊരാൾക്ക് ഇമ്പോർട്ട് ചെയ്യാവുന്ന ഫയൽ, ടാഗുകൾ ഉൾപ്പെടെ");
  L.add("A small program that runs the model on this phone (llama.cpp, MIT licence). It is downloaded once from Hisab's GitHub release, checked against its SHA-256, and kept in Hisab's private storage. Nothing about you is sent.", "ഫോണിൽ മോഡൽ പ്രവർത്തിപ്പിക്കുന്ന ചെറിയ പ്രോഗ്രാം (llama.cpp, MIT ലൈസൻസ്). ഹിസാബിന്റെ GitHub റിലീസിൽ നിന്ന് ഒരിക്കൽ ഡൗൺലോഡ് ചെയ്യും, SHA-256 ഉപയോഗിച്ച് പരിശോധിക്കും, ഹിസാബിന്റെ സ്വകാര്യ സ്റ്റോറേജിൽ സൂക്ഷിക്കും. നിങ്ങളെക്കുറിച്ച് ഒന്നും അയക്കില്ല.");
  L.add("A spreadsheet of your entries to share or save", "പങ്കിടാനോ സേവ് ചെയ്യാനോ ഉള്ള നിങ്ങളുടെ എൻട്രികളുടെ സ്പ്രെഡ്ഷീറ്റ്");
  L.add("Accounts and dues", "അക്കൗണ്ടുകളും കിട്ടാനുള്ളതും");
  L.add("Accounts, categories, budgets, goals", "അക്കൗണ്ടുകൾ, വിഭാഗങ്ങൾ, ബജറ്റുകൾ, ലക്ഷ്യങ്ങൾ");
  L.add("All time", "എല്ലാ കാലവും");
  L.add("Android needs SMS permission, and the phone's battery saver or a stopped app can delay or block background delivery. Messages received while that happened are caught up by Scan last 30 days or on next open.", "SMS വായിക്കാൻ ആൻഡ്രോയിഡിന്റെ അനുമതി വേണം. ഫോണിലെ ബാറ്ററി സേവറോ നിർത്തിയ ആപ്പോ പശ്ചാത്തലത്തിലെ ഡെലിവറി വൈകിക്കുകയോ തടയുകയോ ചെയ്യാം. അങ്ങനെ വന്ന സമയത്ത് കിട്ടിയ സന്ദേശങ്ങൾ \"കഴിഞ്ഞ 30 ദിവസം സ്കാൻ ചെയ്യുക\" വഴിയോ അടുത്ത തവണ ആപ്പ് തുറക്കുമ്പോഴോ ചേർക്കും.");
  L.add("Ask Hisab", "ഹിസാബിനോട് ചോദിക്കുക");
  L.add("Ask Hisab AI", "ഹിസാബ് AI-യോട് ചോദിക്കുക");
  L.add("Ask about your money, add entries by chat", "നിങ്ങളുടെ പണത്തെക്കുറിച്ച് ചോദിക്കുക, ചാറ്റിലൂടെ എൻട്രി ചേർക്കുക");
  L.add("Auto", "ഓട്ടോ");
  L.add("Automatic reminders are off.", "ഓട്ടോമാറ്റിക് ഓർമ്മപ്പെടുത്തലുകൾ ഓഫാണ്.");
  L.add("Backup, export, import, trash bin", "ബാക്കപ്പ്, എക്സ്പോർട്ട്, ഇമ്പോർട്ട്, ട്രാഷ്");
  L.add("Better understanding of messy sentences.", "ക്രമമില്ലാത്ത വാചകങ്ങളും നന്നായി മനസ്സിലാക്കും.");
  L.add("Bring entries in from a file", "ഫയലിൽ നിന്ന് എൻട്രികൾ കൊണ്ടുവരിക");
  L.add("Bring in entries shared with you", "നിങ്ങളുമായി പങ്കിട്ട എൻട്രികൾ കൊണ്ടുവരിക");
  L.add("Busiest days", "തിരക്കേറിയ ദിവസങ്ങൾ");
  L.add("By category", "വിഭാഗം അനുസരിച്ച്");
  L.add("Cash or digital", "ക്യാഷോ ഡിജിറ്റലോ");
  L.add("Chat with a model on this phone", "ഈ ഫോണിലെ മോഡലുമായി ചാറ്റ് ചെയ്യുക");
  L.add("Clear writing. Uses more memory than its size suggests.", "വ്യക്തമായ എഴുത്ത്. വലിപ്പം കണ്ടാൽ തോന്നുന്നതിലും കൂടുതൽ മെമ്മറി ഉപയോഗിക്കും.");
  L.add("Colours, font, text size, home", "നിറങ്ങൾ, ഫോണ്ട്, അക്ഷര വലിപ്പം, ഹോം");
  L.add("DIRECTION", "ദിശ");
  L.add("Daily check, money due", "ദിവസേനയുള്ള പരിശോധന, കിട്ടാനുള്ള പണം");
  L.add("Download, delete, phone check", "ഡൗൺലോഡ്, ഡിലീറ്റ്, ഫോൺ പരിശോധന");
  L.add("Electricity", "വൈദ്യുതി");
  L.add("Engine details, threads, speed test", "എൻജിൻ വിവരങ്ങൾ, ത്രെഡുകൾ, വേഗ പരിശോധന");
  L.add("Entries, accounts, categories, people, budgets, goals, repeats", "എൻട്രികൾ, അക്കൗണ്ടുകൾ, വിഭാഗങ്ങൾ, ആളുകൾ, ബജറ്റുകൾ, ലക്ഷ്യങ്ങൾ, ആവർത്തനങ്ങൾ");
  L.add("Everyone", "എല്ലാവരും");
  L.add("Everything you have noted", "നിങ്ങൾ കുറിച്ചതെല്ലാം");
  L.add("Export everything (CSV)", "എല്ലാം എക്സ്പോർട്ട് ചെയ്യുക (CSV)");
  L.add("FOR PHONES WITH 12 GB MEMORY OR MORE", "12 GB മെമ്മറിയോ അതിലധികമോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("FOR PHONES WITH 16 GB MEMORY OR MORE", "16 GB മെമ്മറിയോ അതിലധികമോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("FOR PHONES WITH 4 GB MEMORY OR MORE", "4 GB മെമ്മറിയോ അതിലധികമോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("FOR PHONES WITH 6 GB MEMORY OR MORE", "6 GB മെമ്മറിയോ അതിലധികമോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("FOR PHONES WITH 8 GB MEMORY OR MORE", "8 GB മെമ്മറിയോ അതിലധികമോ ഉള്ള ഫോണുകൾക്ക്");
  L.add("Good balance for most phones.", "മിക്ക ഫോണുകൾക്കും നല്ല സന്തുലനം.");
  L.add("Good evening", "ശുഭസായാഹ്നം");
  L.add("Good night", "ശുഭ രാത്രി");
  L.add("Good morning", "ശുഭ പ്രഭാതം");
  L.add("Good afternoon", "ശുഭ അപരാഹ്നം");
  L.add("Google Drive backup", "ഗൂഗിൾ ഡ്രൈവ് ബാക്കപ്പ്");
  L.add("High-end phones. Heavy.", "ഉയർന്ന ശേഷിയുള്ള ഫോണുകൾക്ക്. ഭാരമേറിയത്.");
  L.add("High-end phones. Slow on most.", "ഉയർന്ന ശേഷിയുള്ള ഫോണുകൾക്ക്. മിക്കതിലും പതുക്കെയാണ്.");
  L.add("Hisab AI", "ഹിസാബ് AI");
  L.add("Import a shared ledger", "പങ്കിട്ട കണക്ക് ഇമ്പോർട്ട് ചെയ്യുക");
  L.add("Internet", "ഇന്റർനെറ്റ്");
  L.add("Items and GST read on this phone", "സാധനങ്ങളും GST-യും ഈ ഫോണിൽ തന്നെ വായിക്കുന്നു");
  L.add("KEPT THIS MONTH", "ഈ മാസത്തെ മിച്ചം");
  L.add("Kept", "മിച്ചം");
  L.add("Language and privacy", "ഭാഷയും സ്വകാര്യതയും");
  L.add("Lent and borrowed", "കടം കൊടുത്തതും വാങ്ങിയതും");
  L.add("Live and automatic", "തത്സമയവും ഓട്ടോമാറ്റിക്കും");
  L.add("Misc", "മറ്റുള്ളവ");
  L.add("Model, read and write, history, speed", "മോഡൽ, വായന, എഴുത്ത്, ചരിത്രം, വേഗം");
  L.add("Models come straight from huggingface.co to this phone, are checked against their published SHA-256, and stay on this phone. Hisab never sends your entries anywhere. Hisab itself is about 10 MB.", "മോഡലുകൾ huggingface.co-യിൽ നിന്ന് നേരെ ഈ ഫോണിലേക്ക് വരുന്നു, പ്രസിദ്ധീകരിച്ച SHA-256 ഉപയോഗിച്ച് പരിശോധിക്കുന്നു, ഈ ഫോണിൽ തന്നെ നിൽക്കുന്നു. ഹിസാബ് നിങ്ങളുടെ എൻട്രികൾ ഒരിടത്തും അയക്കില്ല. ഹിസാബിന് തന്നെ ഏകദേശം 5 MB മാത്രം.");
  L.add("Monthly or all-time, with charts", "മാസം അല്ലെങ്കിൽ എല്ലാ കാലവും, ചാർട്ടുകളോടെ");
  L.add("Months, totals, compare", "മാസങ്ങൾ, ആകെ തുക, താരതമ്യം");
  L.add("Moves", "കൈമാറ്റങ്ങൾ");
  L.add("Off", "ഓഫ്");
  L.add("Once a day Hisab checks who still owes you and reminds each person at most once every few days. Only people with a phone number are included. Nothing runs in the background otherwise.", "ദിവസത്തിൽ ഒരിക്കൽ ആർക്കൊക്കെ ഇനിയും തരാനുണ്ടെന്ന് ഹിസാബ് നോക്കുകയും ഓരോരുത്തരെയും ഏതാനും ദിവസത്തിലൊരിക്കൽ മാത്രം ഓർമ്മിപ്പിക്കുകയും ചെയ്യും. ഫോൺ നമ്പർ ഉള്ളവരെ മാത്രമേ ഉൾപ്പെടുത്തൂ. അല്ലാതെ പശ്ചാത്തലത്തിൽ ഒന്നും പ്രവർത്തിക്കില്ല.");
  L.add("Read another app's exports on this phone", "മറ്റൊരു ആപ്പിന്റെ എക്സ്പോർട്ടുകൾ ഈ ഫോണിൽ വായിക്കുക");
  L.add("Read from the account each entry uses - UPI itself is not tracked.", "ഓരോ എൻട്രിയും ഉപയോഗിക്കുന്ന അക്കൗണ്ടിൽ നിന്ന് വായിക്കുന്നു. UPI തന്നെ ട്രാക്ക് ചെയ്യുന്നില്ല.");
  L.add("Read out", "വായിച്ചു കേൾപ്പിക്കുക");
  L.add("Read out today", "ഇന്നത്തേത് വായിച്ചു കേൾപ്പിക്കുക");
  L.add("Bank messages are read on this phone only and are never sent, uploaded or used for ads. Unknown senders, OTPs and ambiguous formats are ignored. Coverage is not guaranteed for every Indian bank. A forged sender is possible: always verify in your bank app.", "ബാങ്ക് സന്ദേശങ്ങൾ ഈ ഫോണിൽ മാത്രം വായിക്കുന്നു. അവ ഒരിക്കലും അയക്കുകയോ അപ്‌ലോഡ് ചെയ്യുകയോ പരസ്യത്തിന് ഉപയോഗിക്കുകയോ ചെയ്യില്ല. അറിയാത്ത അയച്ചയാളുടെ സന്ദേശങ്ങൾ, OTP, വ്യക്തമല്ലാത്ത ഫോർമാറ്റുകൾ എന്നിവ അവഗണിക്കും. എല്ലാ ഇന്ത്യൻ ബാങ്കുകളും ഉൾപ്പെടുമെന്ന് ഉറപ്പില്ല. അയച്ചയാളുടെ പേര് വ്യാജമാകാം: എപ്പോഴും ബാങ്ക് ആപ്പിൽ പരിശോധിക്കുക.");
  L.add("Reminders", "ഓർമ്മപ്പെടുത്തലുകൾ");
  L.add("Recommend the app and how to install it", "ആപ്പും ഇൻസ്റ്റാൾ ചെയ്യേണ്ട വിധവും ശുപാർശ ചെയ്യുക");
  L.add("Scan a bill photo", "ബില്ലിന്റെ ഫോട്ടോ സ്കാൻ ചെയ്യുക");
  L.add("Section guides", "വിഭാഗ വഴികാട്ടികൾ");
  L.add("Sender families tested with synthetic examples: SBI, HDFC, ICICI, Axis, Kotak, PNB, Canara, Union, Bank of India, Bank of Baroda, Indian Overseas, Indian Bank, Federal, South Indian, IDFC FIRST, YES, IDBI, AU, RBL, Bandhan. Formats need an account ending and explicit INR/Rs amounts. INR is kept even if your ledger uses another currency. Newer messages replace older snapshots; signed and DR balances are supported. A snapshot over seven days old is labelled older, and is never a live-balance guarantee. These are not bank-certified integrations.", "കൃത്രിമമായി തയ്യാറാക്കിയ ഉദാഹരണങ്ങൾ ഉപയോഗിച്ച് പരീക്ഷിച്ച അയച്ചയാളുടെ വിഭാഗങ്ങൾ: SBI, HDFC, ICICI, Axis, Kotak, PNB, Canara, Union, Bank of India, Bank of Baroda, Indian Overseas, Indian Bank, Federal, South Indian, IDFC FIRST, YES, IDBI, AU, RBL, Bandhan. സന്ദേശത്തിൽ അക്കൗണ്ടിന്റെ അവസാന അക്കങ്ങളും INR/Rs എന്ന് വ്യക്തമായി എഴുതിയ തുകയും വേണം. നിങ്ങളുടെ കണക്ക് മറ്റൊരു കറൻസിയിലാണെങ്കിലും INR നിലനിർത്തും. പുതിയ സന്ദേശങ്ങൾ പഴയ സ്നാപ്ഷോട്ടുകളെ മാറ്റും; പോസിറ്റീവ് അല്ലെങ്കിൽ നെഗറ്റീവ് ചിഹ്നമുള്ളതും DR ആയതുമായ ബാലൻസുകളും പിന്തുണയ്ക്കുന്നു. ഏഴ് ദിവസത്തിലധികം പഴയ സ്നാപ്ഷോട്ടിന് \"പഴയത്\" എന്ന് അടയാളം ഇടും; അത് ഒരിക്കലും തത്സമയ ബാലൻസിന്റെ ഉറപ്പല്ല. ഇവ ബാങ്ക് അംഗീകരിച്ച ഇന്റഗ്രേഷനുകളല്ല.");
  L.add("Share Hisab with a friend", "ഹിസാബ് സുഹൃത്തുമായി പങ്കിടുക");
  L.add("Share a ledger", "കണക്ക് പങ്കിടുക");
  L.add("Short explanations, shown once per section · tap to see them again", "ഓരോ വിഭാഗത്തിനും ഒരിക്കൽ കാണിക്കുന്ന ചെറിയ വിശദീകരണങ്ങൾ · വീണ്ടും കാണാൻ തൊടുക");
  L.add("Shows what went wrong if the app closed. Stays on this phone", "ആപ്പ് അടഞ്ഞുപോയാൽ എന്താണ് തെറ്റിയതെന്ന് കാണിക്കും. ഈ ഫോണിൽ മാത്രം നിൽക്കും");
  L.add("Six months", "ആറ് മാസം");
  L.add("Small and quick. English first.", "ചെറുതും വേഗമേറിയതും. ഇംഗ്ലീഷിൽ മികച്ചത്.");
  L.add("Smallest and fastest. Short answers, weak Malayalam.", "ഏറ്റവും ചെറുതും വേഗമേറിയതും. ഹ്രസ്വമായ ഉത്തരങ്ങൾ, മലയാളം ദുർബലം.");
  L.add("Some transactions arrive with no SMS at all, and some send two or three alerts. Repeated alerts for the same amount, day and person collapse into one entry, and a matching UPI reference is used when present. Transactions with no SMS never appear: the balance difference below flags them, and you can add the entry yourself.", "ചില ഇടപാടുകൾക്ക് SMS വരില്ല, ചിലതിന് രണ്ടോ മൂന്നോ അലർട്ട് വരും. ഒരേ തുകയും ദിവസവും ആളും ഉള്ള ആവർത്തിച്ച അലർട്ടുകൾ ഒരു എൻട്രിയായി ചുരുങ്ങും, ഉണ്ടെങ്കിൽ UPI റഫറൻസ് ഉപയോഗിക്കും. SMS ഇല്ലാത്ത ഇടപാടുകൾ ഒരിക്കലും കാണിക്കില്ല: താഴെയുള്ള ബാലൻസ് വ്യത്യാസം അവ ചൂണ്ടിക്കാട്ടും, എൻട്രി നിങ്ങൾക്ക് തന്നെ ചേർക്കാം.");
  L.add("Speed and threads", "വേഗവും ത്രെഡുകളും");
  L.add("Spending calendar", "ചെലവ് കലണ്ടർ");
  L.add("Statement (PDF)", "സ്റ്റേറ്റ്മെന്റ് (PDF)");
  L.add("Step 1: the AI engine (about 7 MB)", "ഘട്ടം 1: AI എൻജിൻ (ഏകദേശം 7 MB)");
  L.add("Step 3: your balance shows below once a bank message arrives. Tap Scan last 30 days under More options to catch up now.", "ഘട്ടം 3: ബാങ്ക് സന്ദേശം വരുമ്പോൾ നിങ്ങളുടെ ബാലൻസ് താഴെ കാണിക്കും. പഴയ സന്ദേശങ്ങൾ ഇപ്പോൾ തന്നെ ചേർക്കാൻ കൂടുതൽ ഓപ്ഷനുകളിൽ \"കഴിഞ്ഞ 30 ദിവസം സ്കാൻ ചെയ്യുക\" തൊടുക.");
  L.add("Strong English, mid-size.", "മികച്ച ഇംഗ്ലീഷ്, ഇടത്തരം വലിപ്പം.");
  L.add("Switching from another expense app? Pick its screenshots or a PDF export and Hisab reads the entries on this phone. Nothing is uploaded anywhere. You review every entry before anything is saved.", "മറ്റൊരു ചെലവ് ആപ്പിൽ നിന്ന് മാറുകയാണോ? അതിന്റെ സ്ക്രീൻഷോട്ടുകളോ PDF എക്സ്പോർട്ടോ തിരഞ്ഞെടുക്കൂ, ഹിസാബ് ഈ ഫോണിൽ എൻട്രികൾ വായിക്കും. ഒന്നും എവിടെയും അപ്‌ലോഡ് ചെയ്യില്ല. സേവ് ചെയ്യുന്നതിന് മുമ്പ് ഓരോ എൻട്രിയും നിങ്ങൾ പരിശോധിക്കും.");
  L.add("Tap Allow and Hisab reads your phone's memory, processor, graphics chip and free storage to mark each model. It reads only what Android shows any app, on this phone only, and sends nothing.", "അനുവദിക്കുക തൊട്ടാൽ ഹിസാബ് ഫോണിന്റെ മെമ്മറി, പ്രോസസർ, ഗ്രാഫിക്സ് ചിപ്പ്, ബാക്കി സ്റ്റോറേജ് എന്നിവ വായിച്ച് ഓരോ മോഡലും അടയാളപ്പെടുത്തും. ഏത് ആപ്പിനും ആൻഡ്രോയിഡ് കാണിക്കുന്നത് മാത്രമേ വായിക്കൂ, ഈ ഫോണിൽ മാത്രം, ഒന്നും അയക്കില്ല.");
  L.add("This month", "ഈ മാസം");
  L.add("This year", "ഈ വർഷം");
  L.add("Heard", "കേട്ടത്");
  L.add("entries in the Trash", "എൻട്രികൾ ട്രാഷിൽ ഉണ്ട്");
  L.add("Show more", "കൂടുതൽ കാണിക്കുക");
  L.add("Restore all", "എല്ലാം തിരികെ എടുക്കുക");
  L.add("Empty the Trash", "ട്രാഷ് ഒഴിക്കുക");
  L.add("Restore everything?", "എല്ലാം തിരികെ എടുക്കട്ടെ?");
  L.add("Empty the Trash?", "ട്രാഷ് ഒഴിക്കട്ടെ?");
  L.add("Restoring entries", "എൻട്രികൾ തിരികെ എടുക്കുന്നു");
  L.add("Emptying the Trash", "ട്രാഷ് ഒഴിക്കുന്നു");
  L.add("Removing entries...", "എൻട്രികൾ നീക്കുന്നു...");
  L.add("Now in", "ഇപ്പോൾ");
  L.add("Tap for", "മാറാൻ തൊടുക:");
  L.add("Name this profile in Settings, Profiles", "ഈ പ്രൊഫൈലിന് പേരിടുക: ക്രമീകരണം, പ്രൊഫൈലുകൾ");
  L.add("Pie colours", "പൈ നിറങ്ങൾ");
  L.add("Choose the colour of each slice", "ഓരോ ഭാഗത്തിന്റെയും നിറം തിരഞ്ഞെടുക്കുക");
  L.add("Pick the colour of each slice in By category. Slice 1 is your biggest category.", "വിഭാഗം തിരിച്ചുള്ള പൈയിൽ ഓരോ ഭാഗത്തിന്റെയും നിറം തിരഞ്ഞെടുക്കുക. ഭാഗം 1 നിങ്ങളുടെ ഏറ്റവും വലിയ വിഭാഗമാണ്.");
  L.add("Reset colours", "നിറങ്ങൾ പഴയപടിയാക്കുക");
  L.add("Slice", "ഭാഗം");
  L.add("Pie colours reset", "പൈ നിറങ്ങൾ പഴയപടിയാക്കി");
  L.add("Could not understand that. Say it again, a little slower", "മനസ്സിലായില്ല. കുറച്ച് പതുക്കെ ഒന്നുകൂടി പറയുക");
  L.add("Heard nothing. Tap the mic and speak at once", "ഒന്നും കേട്ടില്ല. മൈക്കിൽ തൊട്ട് ഉടനെ പറയുക");
  L.add("Microphone permission is off. Allow it in App info", "മൈക്രോഫോൺ അനുമതി ഓഫ് ആണ്. ആപ്പ് വിവരത്തിൽ അനുവദിക്കുക");
  L.add("No internet for voice typing. Download the offline pack for this language in Google voice typing settings", "വോയ്സ് ടൈപ്പിങ്ങിന് ഇന്റർനെറ്റ് ഇല്ല. Google വോയ്സ് ടൈപ്പിങ് ക്രമീകരണത്തിൽ ഈ ഭാഷയുടെ ഓഫ്‌ലൈൻ പാക്ക് ഡൗൺലോഡ് ചെയ്യുക");
  L.add("Voice typing is busy. Try again in a moment", "വോയ്സ് ടൈപ്പിങ് തിരക്കിലാണ്. അൽപം കഴിഞ്ഞ് ശ്രമിക്കുക");
  L.add("The voice service did not answer", "വോയ്സ് സേവനം പ്രതികരിച്ചില്ല");
  L.add("This language is not installed for voice typing. Add it in Google voice typing settings", "ഈ ഭാഷ വോയ്സ് ടൈപ്പിങ്ങിനായി ഇൻസ്റ്റാൾ ചെയ്തിട്ടില്ല. Google വോയ്സ് ടൈപ്പിങ് ക്രമീകരണത്തിൽ ചേർക്കുക");
  L.add("The microphone could not record", "മൈക്രോഫോണിന് റെക്കോർഡ് ചെയ്യാനായില്ല");
  L.add("Voice typing could not start", "വോയ്സ് ടൈപ്പിങ് തുടങ്ങാനായില്ല");
  L.add("Voice typing stopped", "വോയ്സ് ടൈപ്പിങ് നിന്നു");
  L.add("Android blocks SMS for apps not from a store. In App info, allow restricted settings, then allow SMS", "സ്റ്റോറിൽ നിന്നല്ലാത്ത ആപ്പുകൾക്ക് Android SMS തടയുന്നു. ആപ്പ് വിവരത്തിൽ നിയന്ത്രിത ക്രമീകരണങ്ങൾ അനുവദിക്കുക, എന്നിട്ട് SMS അനുവദിക്കുക");
  L.add("Top notes", "പ്രധാന കുറിപ്പുകൾ");
  L.add("by AiCoN", "AiCoN-ന്റെ");
  L.add("Buy the developer a coffee", "ഡെവലപ്പർക്ക് ഒരു കാപ്പി വാങ്ങി നൽകൂ");
  L.add("Optional. Scan a UPI QR code", "ഐച്ഛികം. UPI QR കോഡ് സ്കാൻ ചെയ്യൂ");
  L.add("Copy UPI ID", "UPI ഐഡി പകർത്തുക");
  L.add("Open in a UPI app", "UPI ആപ്പിൽ തുറക്കുക");
  L.add("No UPI app found on this phone", "ഈ ഫോണിൽ UPI ആപ്പ് കണ്ടില്ല");
  L.add("Tap the QR to open your UPI app", "നിങ്ങളുടെ UPI ആപ്പ് തുറക്കാൻ QR-ൽ തൊടൂ");
  L.add("UPI QR code. Tap to open your UPI app", "UPI QR കോഡ്. UPI ആപ്പ് തുറക്കാൻ തൊടൂ");
  L.add("UPI payment alerts", "UPI പേയ്‌മെന്റ് അലേർട്ടുകൾ");
  L.add("Optional. Off until you switch it on", "ഐച്ഛികം. നിങ്ങൾ ഓൺ ആക്കുന്നതുവരെ ഓഫ്");
  L.add("Hisab can read payment alerts from your UPI apps and add them as entries. This is off until you switch it on. Only the apps you allow are read. The alert text is read on this phone, used once to make the entry and then dropped. Nothing is stored except the entry, and nothing is sent anywhere.", "നിങ്ങളുടെ UPI ആപ്പുകളിലെ പേയ്‌മെന്റ് അലേർട്ടുകൾ Hisab-ന് വായിച്ച് എൻട്രികളായി ചേർക്കാം. നിങ്ങൾ ഓൺ ആക്കുന്നതുവരെ ഇത് ഓഫ് ആണ്. നിങ്ങൾ അനുവദിക്കുന്ന ആപ്പുകൾ മാത്രമേ വായിക്കൂ. അലേർട്ടിലെ വാചകം ഈ ഫോണിൽ വായിച്ച് എൻട്രി ഉണ്ടാക്കാൻ ഒരിക്കൽ ഉപയോഗിച്ച് ഉടൻ ഒഴിവാക്കും. എൻട്രി അല്ലാതെ ഒന്നും സൂക്ഷിക്കില്ല, ഒന്നും എവിടേക്കും അയക്കില്ല.");
  L.add("Android notification access: on", "Android നോട്ടിഫിക്കേഷൻ ആക്‌സസ്: ഓൺ");
  L.add("Android notification access: off", "Android നോട്ടിഫിക്കേഷൻ ആക്‌സസ്: ഓഫ്");
  L.add("Read UPI payment alerts", "UPI പേയ്‌മെന്റ് അലേർട്ടുകൾ വായിക്കുക");
  L.add("Choose an account first", "ആദ്യം ഒരു അക്കൗണ്ട് തിരഞ്ഞെടുക്കൂ");
  L.add("Allow notification access?", "നോട്ടിഫിക്കേഷൻ ആക്‌സസ് അനുവദിക്കണോ?");
  L.add("Android will open its notification access page. Find Hisab and switch it on. Hisab reads only the apps you allow here and drops every other alert at once. You can switch it off in Android at any time.", "Android അതിന്റെ നോട്ടിഫിക്കേഷൻ ആക്‌സസ് പേജ് തുറക്കും. അവിടെ Hisab കണ്ടെത്തി ഓൺ ആക്കൂ. ഇവിടെ നിങ്ങൾ അനുവദിക്കുന്ന ആപ്പുകൾ മാത്രമേ Hisab വായിക്കൂ, മറ്റെല്ലാ അലേർട്ടുകളും ഉടൻ ഒഴിവാക്കും. Android-ൽ എപ്പോൾ വേണമെങ്കിലും ഓഫ് ആക്കാം.");
  L.add("Add entries to", "എൻട്രികൾ ചേർക്കേണ്ടത്");
  L.add("Choose an account", "അക്കൗണ്ട് തിരഞ്ഞെടുക്കൂ");
  L.add("When a payment is found", "പേയ്‌മെന്റ് കണ്ടെത്തുമ്പോൾ");
  L.add("Add it for me", "എനിക്കുവേണ്ടി ചേർക്കുക");
  L.add("Ask me first", "ആദ്യം എന്നോട് ചോദിക്കുക");
  L.add("Same as main setting", "പ്രധാന ക്രമീകരണം പോലെ");
  L.add("Add UPI entries to", "UPI എൻട്രികൾ ചേർക്കേണ്ട അക്കൗണ്ട്");
  L.add("Add payments I make as expenses", "ഞാൻ നടത്തുന്ന പേയ്‌മെന്റുകൾ ചെലവായി ചേർക്കുക");
  L.add("Also add money received as income", "ലഭിച്ച പണം വരുമാനമായും ചേർക്കുക");
  L.add("Show a notice when an entry is added", "എൻട്രി ചേർക്കുമ്പോൾ അറിയിപ്പ് കാണിക്കുക");
  L.add("Keep a short log of what was read", "വായിച്ചതിന്റെ ചെറിയ ലോഗ് സൂക്ഷിക്കുക");
  L.add("The log keeps the amount, the name and the result. It never keeps the words of the alert.", "ലോഗിൽ തുകയും പേരും ഫലവും മാത്രം. അലേർട്ടിലെ വാചകം ഒരിക്കലും സൂക്ഷിക്കില്ല.");
  L.add("Read any app that shows a UPI payment", "UPI പേയ്‌മെന്റ് കാണിക്കുന്ന ഏത് ആപ്പും വായിക്കുക");
  L.add("With this on, Hisab looks at the text of every alert on this phone, in memory only, to find UPI payments. Alerts that are not UPI payments are dropped at once. Messaging and email apps are skipped. Turn it off to read only the apps in the list.", "ഇത് ഓണാണെങ്കിൽ, UPI പേയ്‌മെന്റുകൾ കണ്ടെത്താൻ ഈ ഫോണിലെ എല്ലാ അലേർട്ടുകളുടെയും വാചകം Hisab മെമ്മറിയിൽ മാത്രം പരിശോധിക്കും. UPI പേയ്‌മെന്റ് അല്ലാത്ത അലേർട്ടുകൾ ഉടൻ ഒഴിവാക്കും. മെസേജിങ്, ഇമെയിൽ ആപ്പുകൾ ഒഴിവാക്കും. ലിസ്റ്റിലെ ആപ്പുകൾ മാത്രം വായിക്കാൻ ഇത് ഓഫ് ആക്കൂ.");
  L.add("Apps", "ആപ്പുകൾ");
  L.add("Rules", "നിയമങ്ങൾ");
  L.add("Minimum, words, categories, formats", "കുറഞ്ഞ തുക, വാക്കുകൾ, വിഭാഗങ്ങൾ, ഫോർമാറ്റുകൾ");
  L.add("Review", "പരിശോധന");
  L.add("Waiting, log, added", "കാത്തിരിക്കുന്നത്, ലോഗ്, ചേർത്തത്");
  L.add("Try a notification text", "ഒരു അലേർട്ട് വാചകം പരീക്ഷിക്കൂ");
  L.add("Clear UPI alert data", "UPI അലേർട്ട് ഡാറ്റ മായ്ക്കുക");
  L.add("Clear UPI alert data?", "UPI അലേർട്ട് ഡാറ്റ മായ്ക്കണോ?");
  L.add("This removes the log, the waiting list and the list of added entries kept here. Entries already in your ledger stay.", "ഇവിടെ സൂക്ഷിച്ച ലോഗ്, കാത്തിരിപ്പ് പട്ടിക, ചേർത്ത എൻട്രികളുടെ പട്ടിക എന്നിവ നീക്കും. ലെഡ്ജറിൽ ഉള്ള എൻട്രികൾ അതേപടി നിൽക്കും.");
  L.add("Alert wording differs by app and version. The formats here are written from examples and are not checked on every phone. If an alert is missed, add the entry by hand. Entries from alerts go only to the account you chose.", "അലേർട്ടിലെ വാക്കുകൾ ആപ്പും പതിപ്പും അനുസരിച്ച് മാറും. ഇവിടത്തെ ഫോർമാറ്റുകൾ ഉദാഹരണങ്ങളിൽ നിന്ന് എഴുതിയതാണ്, എല്ലാ ഫോണിലും പരിശോധിച്ചിട്ടില്ല. ഒരു അലേർട്ട് വിട്ടുപോയാൽ എൻട്രി കൈകൊണ്ട് ചേർക്കൂ. അലേർട്ടിൽ നിന്നുള്ള എൻട്രികൾ നിങ്ങൾ തിരഞ്ഞെടുത്ത അക്കൗണ്ടിൽ മാത്രം ചേരും.");
  L.add("Notification access page not found. Open Android Settings and look for Notification access", "നോട്ടിഫിക്കേഷൻ ആക്‌സസ് പേജ് കണ്ടില്ല. Android ക്രമീകരണത്തിൽ Notification access നോക്കൂ");
  L.add("If Hisab is greyed out, open App info, tap the three dots and allow restricted settings", "Hisab ചാരനിറത്തിലാണെങ്കിൽ App info തുറന്ന് മൂന്ന് കുത്തുകളിൽ തൊട്ട് restricted settings അനുവദിക്കൂ");
  L.add("Tap an app to change how it is read. The package names are written from memory and may not match every phone. If an app is missing, add it by package name.", "ഒരു ആപ്പിൽ തൊട്ട് അത് എങ്ങനെ വായിക്കണമെന്ന് മാറ്റാം. പാക്കേജ് പേരുകൾ ഓർമ്മയിൽ നിന്ന് എഴുതിയതാണ്, എല്ലാ ഫോണിലും ശരിയാകണമെന്നില്ല. ഒരു ആപ്പ് ഇല്ലെങ്കിൽ പാക്കേജ് പേര് ഉപയോഗിച്ച് ചേർക്കൂ.");
  L.add("Apps you added", "നിങ്ങൾ ചേർത്ത ആപ്പുകൾ");
  L.add("Add an app by package name", "പാക്കേജ് പേര് ഉപയോഗിച്ച് ആപ്പ് ചേർക്കുക");
  L.add("Add an app", "ആപ്പ് ചേർക്കുക");
  L.add("Package name (like com.example.pay)", "പാക്കേജ് പേര് (com.example.pay പോലെ)");
  L.add("That is not a valid package name", "ഇത് ശരിയായ പാക്കേജ് പേര് അല്ല");
  L.add("On", "ഓൺ");
  L.add("Turn this app off", "ഈ ആപ്പ് ഓഫ് ആക്കുക");
  L.add("Turn this app on", "ഈ ആപ്പ് ഓൺ ആക്കുക");
  L.add("Remove this app", "ഈ ആപ്പ് നീക്കുക");
  L.add("Remove this app?", "ഈ ആപ്പ് നീക്കണോ?");
  L.add("Hisab will stop reading it.", "Hisab ഇത് വായിക്കുന്നത് നിർത്തും.");
  L.add("Smallest amount to add", "ചേർക്കാനുള്ള കുറഞ്ഞ തുക");
  L.add("Amount in rupees, 0 for none", "രൂപയിലെ തുക, ഇല്ലെങ്കിൽ 0");
  L.add("Enter a number", "ഒരു സംഖ്യ നൽകൂ");
  L.add("No minimum", "കുറഞ്ഞ തുക ഇല്ല");
  L.add("Words to ignore", "അവഗണിക്കേണ്ട വാക്കുകൾ");
  L.add("Words, separated by commas", "വാക്കുകൾ, കോമ ഇട്ട് വേർതിരിക്കുക");
  L.add("Same payment in SMS and in the app", "SMS-ലും ആപ്പിലും വന്ന ഒരേ പേയ്‌മെന്റ്");
  L.add("Minutes to treat as one payment, 0 to turn off", "ഒരു പേയ്‌മെന്റായി കണക്കാക്കേണ്ട മിനിറ്റ്, ഓഫ് ആക്കാൻ 0");
  L.add("Never join", "ഒരിക്കലും ചേർക്കില്ല");
  L.add("Read only between", "ഇതിനിടയിൽ മാത്രം വായിക്കുക");
  L.add("From hour (0 to 23)", "തുടങ്ങുന്ന മണിക്കൂർ (0 മുതൽ 23 വരെ)");
  L.add("To hour (0 to 23). Leave both empty for all day", "അവസാന മണിക്കൂർ (0 മുതൽ 23 വരെ). ദിവസം മുഴുവൻ എങ്കിൽ രണ്ടും ഒഴിച്ചിടൂ");
  L.add("All day", "ദിവസം മുഴുവൻ");
  L.add("Enter hours from 0 to 23", "0 മുതൽ 23 വരെയുള്ള മണിക്കൂർ നൽകൂ");
  L.add("Skip offers, codes and requests", "ഓഫറുകൾ, കോഡുകൾ, അഭ്യർത്ഥനകൾ ഒഴിവാക്കുക");
  L.add("Category rules", "വിഭാഗ നിയമങ്ങൾ");
  L.add("If the name has the word, the entry goes to that category.", "പേരിൽ ആ വാക്ക് ഉണ്ടെങ്കിൽ എൻട്രി ആ വിഭാഗത്തിലേക്ക് പോകും.");
  L.add("Remove this rule?", "ഈ നിയമം നീക്കണോ?");
  L.add("Your own formats", "നിങ്ങളുടെ സ്വന്തം ഫോർമാറ്റുകൾ");
  L.add("For an alert Hisab does not read, write it with {amount} and {who} in place of the number and the name. Example: Paid {amount} to {who}", "Hisab വായിക്കാത്ത ഒരു അലേർട്ടിന്, സംഖ്യയുടെയും പേരിന്റെയും സ്ഥാനത്ത് {amount}, {who} എന്ന് എഴുതൂ. ഉദാഹരണം: Paid {amount} to {who}");
  L.add("Money received", "ലഭിച്ച പണം");
  L.add("Payment made", "നടത്തിയ പേയ്‌മെന്റ്");
  L.add("Remove this format?", "ഈ ഫോർമാറ്റ് നീക്കണോ?");
  L.add("New category rule", "പുതിയ വിഭാഗ നിയമം");
  L.add("Word in the name", "പേരിലെ വാക്ക്");
  L.add("Next", "അടുത്തത്");
  L.add("Enter a word", "ഒരു വാക്ക് നൽകൂ");
  L.add("New format", "പുതിയ ഫോർമാറ്റ്");
  L.add("Format, with {amount} and {who}", "{amount}, {who} ഉള്ള ഫോർമാറ്റ്");
  L.add("The format needs {amount}", "ഫോർമാറ്റിൽ {amount} വേണം");
  L.add("This format is for", "ഈ ഫോർമാറ്റ് ഇതിനാണ്");
  L.add("Waiting for you", "നിങ്ങൾക്കായി കാത്തിരിക്കുന്നു");
  L.add("Nothing is waiting.", "ഒന്നും കാത്തിരിക്കുന്നില്ല.");
  L.add("Add it", "ചേർക്കുക");
  L.add("Ignore", "അവഗണിക്കുക");
  L.add("That account is gone. Choose another account", "ആ അക്കൗണ്ട് ഇല്ല. മറ്റൊരു അക്കൗണ്ട് തിരഞ്ഞെടുക്കൂ");
  L.add("What was read", "വായിച്ചത്");
  L.add("Nothing yet.", "ഇതുവരെ ഒന്നുമില്ല.");
  L.add("Not read as a payment", "പേയ്‌മെന്റ് ആയി വായിച്ചില്ല");
  L.add("Money received is off", "ലഭിച്ച പണം ഓഫ് ആണ്");
  L.add("Payments out are off", "പുറത്തേക്കുള്ള പേയ്‌മെന്റുകൾ ഓഫ് ആണ്");
  L.add("Below your minimum", "നിങ്ങളുടെ കുറഞ്ഞ തുകയ്ക്ക് താഴെ");
  L.add("Has a word you ignore", "നിങ്ങൾ അവഗണിക്കുന്ന വാക്ക് ഉണ്ട്");
  L.add("No account chosen", "അക്കൗണ്ട് തിരഞ്ഞെടുത്തിട്ടില്ല");
  L.add("Added", "ചേർത്തു");
  L.add("Added from UPI alerts", "UPI അലേർട്ടുകളിൽ നിന്ന് ചേർത്തത്");
  L.add("Title", "ശീർഷകം");
  L.add("Text", "വാചകം");
  L.add("Google Pay", "Google Pay");
  L.add("PhonePe", "PhonePe");
  L.add("Paytm", "Paytm");
  L.add("BHIM", "BHIM");
  L.add("Amazon Pay", "Amazon Pay");
  L.add("CRED", "CRED");
  L.add("Navi", "Navi");
  L.add("super.money", "super.money");
  L.add("MobiKwik", "MobiKwik");
  L.add("Freecharge", "Freecharge");
  L.add("Airtel Thanks", "Airtel Thanks");
  L.add("SBI YONO", "SBI YONO");
  L.add("SBI YONO Lite", "SBI YONO Lite");
  L.add("HDFC Bank", "HDFC Bank");
  L.add("PayZapp", "PayZapp");
  L.add("ICICI iMobile", "ICICI iMobile");
  L.add("Axis Pay", "Axis Pay");
  L.add("Axis Mobile", "Axis Mobile");
  L.add("Kotak", "Kotak");
  L.add("IDFC FIRST", "IDFC FIRST");
  L.add("FedMobile", "FedMobile");
  L.add("Support the developer", "ഡെവലപ്പറെ പിന്തുണയ്ക്കൂ");
  L.add("Hisab is free and stays free. If it helps you, you can buy the developer a coffee. This is optional and changes nothing in the app.", "ഹിസാബ് സൗജന്യമാണ്, സൗജന്യമായി തന്നെ തുടരും. ഇത് ഉപകാരപ്പെട്ടെങ്കിൽ ഡെവലപ്പർക്ക് ഒരു കാപ്പി വാങ്ങി നൽകാം. ഇത് ഐച്ഛികമാണ്, ആപ്പിൽ ഒന്നും മാറില്ല.");
  L.add("UPI QR code", "UPI QR കോഡ്");
  L.add("Scan it with any UPI app", "ഏതെങ്കിലും UPI ആപ്പ് ഉപയോഗിച്ച് സ്കാൻ ചെയ്യൂ");
  L.add("Hisab does not handle payments. Your UPI app does.", "ഹിസാബ് പണമിടപാട് കൈകാര്യം ചെയ്യില്ല. നിങ്ങളുടെ UPI ആപ്പ് ചെയ്യും.");
  L.add("Version, share Hisab", "പതിപ്പ്, ഹിസാബ് പങ്കിടുക");
  L.add("WHO'S IN (BESIDES YOU)", "ആരൊക്കെയുണ്ട് (നിങ്ങളെ കൂടാതെ)");
  L.add("WhatsApp opens the chat with the message written; Android does not allow apps to send WhatsApp messages automatically, so you press send there. SMS is sent by your phone without another tap when SMS is chosen. Standard carrier SMS charges apply to SMS. Reminders go only to people who owe you right now, never about what you owe others.", "WhatsApp സന്ദേശം എഴുതിയ നിലയിൽ ചാറ്റ് തുറക്കും. ആപ്പുകൾക്ക് WhatsApp സന്ദേശങ്ങൾ സ്വയം അയക്കാൻ ആൻഡ്രോയിഡ് അനുവദിക്കില്ല, അതിനാൽ അവിടെ അയക്കുക ബട്ടൺ നിങ്ങൾ തന്നെ അമർത്തണം. SMS തിരഞ്ഞെടുത്താൽ വീണ്ടും തൊടാതെ ഫോൺ തന്നെ അയക്കും. SMS-ന് മൊബൈൽ കമ്പനിയുടെ സാധാരണ SMS നിരക്ക് ബാധകമാണ്. ഓർമ്മപ്പെടുത്തലുകൾ ഇപ്പോൾ നിങ്ങൾക്ക് തരാനുള്ളവർക്ക് മാത്രമാണ്, നിങ്ങൾ മറ്റുള്ളവർക്ക് കൊടുക്കാനുള്ളതിനെക്കുറിച്ച് ഒരിക്കലും അല്ല.");
  L.add("Where it went", "എവിടേക്ക് പോയി");
  L.add("Which models for how much memory", "എത്ര മെമ്മറിക്ക് ഏത് മോഡലുകൾ");
  L.add("You spend the most on Sundays.", "ഞായറാഴ്ചകളിലാണ് നിങ്ങൾ ഏറ്റവും കൂടുതൽ ചെലവാക്കുന്നത്.");
  L.add("You spend the most on Mondays.", "തിങ്കളാഴ്ചകളിലാണ് നിങ്ങൾ ഏറ്റവും കൂടുതൽ ചെലവാക്കുന്നത്.");
  L.add("You spend the most on Tuesdays.", "ചൊവ്വാഴ്ചകളിലാണ് നിങ്ങൾ ഏറ്റവും കൂടുതൽ ചെലവാക്കുന്നത്.");
  L.add("You spend the most on Wednesdays.", "ബുധനാഴ്ചകളിലാണ് നിങ്ങൾ ഏറ്റവും കൂടുതൽ ചെലവാക്കുന്നത്.");
  L.add("You spend the most on Thursdays.", "വ്യാഴാഴ്ചകളിലാണ് നിങ്ങൾ ഏറ്റവും കൂടുതൽ ചെലവാക്കുന്നത്.");
  L.add("You spend the most on Fridays.", "വെള്ളിയാഴ്ചകളിലാണ് നിങ്ങൾ ഏറ്റവും കൂടുതൽ ചെലവാക്കുന്നത്.");
  L.add("You spend the most on Saturdays.", "ശനിയാഴ്ചകളിലാണ് നിങ്ങൾ ഏറ്റവും കൂടുതൽ ചെലവാക്കുന്നത്.");
  L.add("Your entries stay on this phone. If you want, Hisab can also keep a private backup in the hidden app folder of your own Google Drive, so a new phone can restore everything.", "നിങ്ങളുടെ എൻട്രികൾ ഈ ഫോണിൽ തന്നെ നിൽക്കും. വേണമെങ്കിൽ പുതിയ ഫോണിൽ എല്ലാം തിരികെ കിട്ടാൻ നിങ്ങളുടെ സ്വന്തം ഗൂഗിൾ ഡ്രൈവിലെ മറഞ്ഞിരിക്കുന്ന ആപ്പ് ഫോൾഡറിൽ ഹിസാബിന് ഒരു സ്വകാര്യ ബാക്കപ്പും സൂക്ഷിക്കാം.");
  L.add("Show more entries", "കൂടുതൽ എൻട്രികൾ കാണിക്കുക");
  L.add("Reduce motion", "ചലനം കുറയ്ക്കുക");
  L.add("Full", "പൂർണ്ണം");
  L.add("Simple", "ലളിതം");
  L.add("Vibration and reduce motion", "വൈബ്രേഷനും ചലനം കുറയ്ക്കലും");
  L.add("Turns off slide, fade and chart animations. Starts on by default for phones with little memory. Also follows the Android setting that removes animations.", "സ്ലൈഡ്, ഫേഡ്, ചാർട്ട് ആനിമേഷനുകൾ ഓഫാക്കും. മെമ്മറി കുറഞ്ഞ ഫോണുകളിൽ ആദ്യം തന്നെ ഓണായിരിക്കും. ആനിമേഷൻ ഒഴിവാക്കാനുള്ള ആൻഡ്രോയിഡ് ക്രമീകരണവും പിന്തുടരും.");
  L.add("Backup limits", "ബാക്കപ്പ് പരിധികൾ");
  L.add("Wi-Fi only, gap between uploads, daily cap", "Wi-Fi മാത്രം, അപ്‌ലോഡുകൾ തമ്മിലുള്ള ഇടവേള, ദിവസ പരിധി");
  L.add("Upload on Wi-Fi only", "Wi-Fi ഉള്ളപ്പോൾ മാത്രം അപ്‌ലോഡ് ചെയ്യുക");
  L.add("Confirm needed. ", "സ്ഥിരീകരണം വേണം. ");
  L.add("Sky", "ആകാശനീല"); L.add("Mint", "പുതിന"); L.add("Rose", "റോസ്"); L.add("Sage", "സേജ്"); L.add("Sand", "മണൽ");
  L.add("Teal", "ടീൽ"); L.add("Lime", "ലൈം"); L.add("Lilac", "ലിലാക്"); L.add("Coral", "പവിഴം"); L.add("Peach", "പീച്ച്");
  L.add("Ice", "ഐസ്"); L.add("Aqua", "അക്വാ"); L.add("Butter", "വെണ്ണ"); L.add("Apricot", "ആപ്രിക്കോട്ട്"); L.add("Lavender", "ലാവെൻഡർ");
  L.add("Periwinkle", "പെരിവിങ്കിൾ"); L.add("Black and White", "കറുപ്പും വെളുപ്പും");
  L.add("Add", "ചേർക്കുക"); L.add("Add entry", "എൻട്രി ചേർക്കുക"); L.add("Add typed entry", "ടൈപ്പ് ചെയ്ത എൻട്രി ചേർക്കുക");
  L.add("Back", "തിരികെ"); L.add("Calendar view", "കലണ്ടർ കാഴ്ച"); L.add("More filters", "കൂടുതൽ ഫിൽറ്ററുകൾ");
  L.add("Move", "മാറ്റുക"); L.add("Next month", "അടുത്ത മാസം"); L.add("Previous month", "മുൻ മാസം");
  L.add("Say it", "പറയുക"); L.add("Send", "അയക്കുക"); L.add("Wallpaper", "വാൾപേപ്പർ"); L.add("owes you", "നിങ്ങൾക്ക് തരാനുണ്ട്");
  L.add("Hisab AI. Ask about your money. Runs on this phone.", "ഹിസാബ് AI. നിങ്ങളുടെ പണത്തെക്കുറിച്ച് ചോദിക്കുക. ഈ ഫോണിൽ പ്രവർത്തിക്കുന്നു.");
  L.add("Tap to pick a currency", "കറൻസി തിരഞ്ഞെടുക്കാൻ തൊടുക");
  L.add("Other code", "മറ്റൊരു കോഡ്");
  L.add("Type 3 letters, like NOK", "3 അക്ഷരം ടൈപ്പ് ചെയ്യുക, ഉദാ: NOK");
  L.add("UAE dirham", "യുഎഇ ദിർഹം");
  L.add("Saudi riyal", "സൗദി റിയാൽ");
  L.add("Qatari riyal", "ഖത്തർ റിയാൽ");
  L.add("Kuwaiti dinar", "കുവൈത്ത് ദിനാർ");
  L.add("Omani rial", "ഒമാൻ റിയാൽ");
  L.add("Bahraini dinar", "ബഹ്റൈൻ ദിനാർ");
  L.add("Jordanian dinar", "ജോർദാൻ ദിനാർ");
  L.add("Egyptian pound", "ഈജിപ്ഷ്യൻ പൗണ്ട്");
  L.add("US dollar", "യുഎസ് ഡോളർ");
  L.add("Euro", "യൂറോ");
  L.add("British pound", "ബ്രിട്ടീഷ് പൗണ്ട്");
  L.add("Chinese yuan", "ചൈനീസ് യുവാൻ");
  L.add("Canadian dollar", "കനേഡിയൻ ഡോളർ");
  L.add("Australian dollar", "ഓസ്ട്രേലിയൻ ഡോളർ");
  L.add("Singapore dollar", "സിംഗപ്പൂർ ഡോളർ");
  L.add("Malaysian ringgit", "മലേഷ്യൻ റിംഗിറ്റ്");
  L.add("Japanese yen", "ജാപ്പനീസ് യെൻ");
  L.add("Swiss franc", "സ്വിസ് ഫ്രാങ്ക്");
  L.add("Sri Lankan rupee", "ശ്രീലങ്കൻ രൂപ");
  L.add("Thai baht", "തായ് ബാറ്റ്");
  L.add("Turkish lira", "തുർക്കിഷ് ലിറ");
  L.add("New Zealand dollar", "ന്യൂസിലൻഡ് ഡോളർ");
  L.add("Move earlier", "മുമ്പിലേക്ക് മാറ്റുക");
  L.add("Move later", "പിന്നിലേക്ക് മാറ്റുക");
  L.add("Delete category", "വിഭാഗം ഇല്ലാതാക്കുക");
  L.add("Already first", "ഇപ്പോൾ തന്നെ ആദ്യം");
  L.add("Already last", "ഇപ്പോൾ തന്നെ അവസാനം");
  L.add("Delete this category?", "ഈ വിഭാഗം ഇല്ലാതാക്കണോ?");
  L.add("Entries in it move to Others. Budgets for it are removed.", "ഇതിലെ എൻട്രികൾ 'മറ്റുള്ളവ'യിലേക്ക് മാറും. ഇതിന്റെ ബജറ്റുകൾ നീക്കം ചെയ്യും.");
  L.add("If a notification only says Protected message, your phone's app lock is hiding the amount, and Hisab cannot read it. Turn off hide notification content for your bank app, or use bank SMS. Banks send an SMS to the payer. For money received, many send one only for larger credits, so small credits may need a manual entry.", "നോട്ടിഫിക്കേഷനിൽ 'Protected message' എന്ന് മാത്രം കണ്ടാൽ, ഫോണിന്റെ ആപ്പ് ലോക്ക് തുക മറച്ചിരിക്കുകയാണ്, ഹിസാബിന് അത് വായിക്കാനാവില്ല. ബാങ്ക് ആപ്പിന് 'നോട്ടിഫിക്കേഷൻ ഉള്ളടക്കം മറയ്ക്കുക' ഓഫ് ചെയ്യുക, അല്ലെങ്കിൽ ബാങ്ക് SMS ഉപയോഗിക്കുക. പണം അയച്ച ആൾക്ക് ബാങ്ക് SMS അയക്കും. പണം കിട്ടിയാൽ പല ബാങ്കുകളും വലിയ തുകയ്ക്ക് മാത്രമേ SMS അയക്കൂ, അതുകൊണ്ട് ചെറിയ തുകകൾ കൈകൊണ്ട് ചേർക്കേണ്ടി വരാം.");
  MoreIcons.translate();
  L.add("Hisab brain (offline helper for chat)", "ഹിസാബ് ബ്രെയിൻ (ചാറ്റിന് ഓഫ്‌ലൈൻ സഹായി)");
  L.add("Default", "സാധാരണ");
  L.add("Background", "പശ്ചാത്തലം");
  L.add("Surface", "പ്രതലം");
  L.add("Cards", "കാർഡുകൾ");
  L.add("Soft text", "മങ്ങിയ അക്ഷരം");
  L.add("Lines", "വരകൾ");
  L.add("Colour theme", "നിറ തീം");
  L.add("Customise this theme", "ഈ തീം ഇഷ്ടാനുസരണം മാറ്റുക");
  L.add("Change any colour, or reset", "ഏത് നിറവും മാറ്റാം, അല്ലെങ്കിൽ പഴയതാക്കാം");
  L.add("Reset to the theme colours", "തീമിന്റെ നിറങ്ങളിലേക്ക് മടങ്ങുക");
  L.add("Changes here apply to the mode you are in now, light or dark.", "ഇവിടത്തെ മാറ്റം ഇപ്പോഴത്തെ മോഡിന് (ലൈറ്റ് അല്ലെങ്കിൽ ഡാർക്ക്) മാത്രം ബാധകം.");
  L.add("Midnight Emerald", "മിഡ്‌നൈറ്റ് എമറാൾഡ്");
  L.add("Sunset Coral", "സൺസെറ്റ് കോറൽ");
  L.add("Arctic Ice", "ആർട്ടിക് ഐസ്");
  L.add("Royal Sapphire", "റോയൽ സഫയർ");
  L.add("Champagne Gold", "ഷാംപെയ്ൻ ഗോൾഡ്");
  L.add("Dusty Rose", "ഡസ്റ്റി റോസ്");
  L.add("Cyber Lime", "സൈബർ ലൈം");
  L.add("Teal Ocean", "ടീൽ ഓഷ്യൻ");
  L.add("Amethyst", "അമെഥിസ്റ്റ്");
  L.add("Burnt Copper", "ബേൺറ്റ് കോപ്പർ");
  L.add("That is the largest amount Hisab can hold", "ഇതാണ് ഹിസാബിന് സൂക്ഷിക്കാവുന്ന ഏറ്റവും വലിയ തുക");
  // backgrounds and glass (1.0.64)
  L.add("Glass", "ഗ്ലാസ്");
  L.add("Glass surfaces", "ഗ്ലാസ് പ്രതലങ്ങൾ");
  L.add("Detail", "വിശദാംശം");
  L.add("My photo", "എന്റെ ഫോട്ടോ");
  L.add("Use a photo from my phone", "എന്റെ ഫോണിലെ ഫോട്ടോ ഉപയോഗിക്കുക");
  L.add("In use", "ഉപയോഗത്തിൽ");
  L.add("Reset to the default background", "സ്വതവേയുള്ള പശ്ചാത്തലത്തിലേക്ക് മടക്കുക");
  L.add("Background set", "പശ്ചാത്തലം മാറ്റി");
  L.add("Default background restored", "സ്വതവേയുള്ള പശ്ചാത്തലം തിരികെ വന്നു");
  L.add("That image could not be read", "ആ ചിത്രം വായിക്കാനായില്ല");
  L.add("That image could not be used", "ആ ചിത്രം ഉപയോഗിക്കാനായില്ല");
  L.add("No image picked", "ചിത്രം തിരഞ്ഞെടുത്തില്ല");
  L.add("Midnight", "അർധരാത്രി");
  L.add("Pick what sits behind your entries. A soft scrim is drawn over the image so text and cards stay readable.", "നിങ്ങളുടെ കണക്കുകൾക്ക് പിന്നിൽ എന്ത് കാണണം എന്ന് തിരഞ്ഞെടുക്കൂ. ചിത്രത്തിന് മേലെ ഒരു മങ്ങിയ പാളി വരയ്ക്കുന്നതിനാൽ അക്ഷരങ്ങളും കാർഡുകളും വായിക്കാം.");
  L.add("A photo is copied into Hisab's own storage, sealed with the same key as your attachments, and never uploaded. Hisab reads it once when you pick it, so it needs no photo-library permission.", "ഫോട്ടോ ഹിസാബിന്റെ സ്വന്തം സ്റ്റോറേജിലേക്ക് പകർത്തി, അറ്റാച്ച്മെന്റുകളുടെ അതേ കീ ഉപയോഗിച്ച് സീൽ ചെയ്യുന്നു; ഒരിക്കലും അപ്ലോഡ് ചെയ്യില്ല. തിരഞ്ഞെടുക്കുമ്പോൾ ഒരിക്കൽ മാത്രം വായിക്കുന്നു, അതിനാൽ ഫോട്ടോ ലൈബ്രറി അനുമതി വേണ്ട.");
  L.add("The dock and sheets are real glass: they bend the background behind them and catch a light line along the edge. Off gives the flat surfaces of 1.0.63.", "ഡോക്കും ഷീറ്റുകളും യഥാർത്ഥ ഗ്ലാസാണ്: പിന്നിലെ പശ്ചാത്തലത്തെ വളയ്ക്കുകയും അരികിൽ വെളിച്ചരേഖ കാണിക്കുകയും ചെയ്യുന്നു. ഓഫ് ചെയ്താൽ 1.0.63-ലെ പരന്ന പ്രതലങ്ങൾ.");
  L.add("Simple draws the glass without bending the background, for phones that stutter. Hisab also drops to Simple on its own if a phone cannot keep up.", "വളയ്ക്കാതെ ഗ്ലാസ് വരയ്ക്കുന്ന ലളിത രീതി, വലിച്ചുനീട്ടുന്ന ഫോണുകൾക്ക്. ഫോണിന് വേഗം പിടിക്കാനാകില്ലെങ്കിൽ ഹിസാബ് സ്വയം ലളിത രീതിയിലേക്ക് മാറും.");

  // background slot names (1.0.64)

  // background slot names (1.0.64, premium set)
  L.add("Lime Eclipse", "നാരങ്ങ ഗ്രഹണം");
  L.add("Mint Glass", "പുതിന ഗ്ലാസ്");
  L.add("Deep Ribbon", "ആഴത്തിലെ റിബൺ");
  L.add("Paper Dunes", "കടലാസ് മണൽക്കൂനകൾ");
  L.add("Forest Dunes", "കാട്ടിലെ മണൽക്കൂനകൾ");
  L.add("Lime Halo", "നാരങ്ങ വലയം");
  L.add("Indigo Dunes", "ഇൻഡിഗോ മണൽക്കൂനകൾ");
  L.add("Blue Glass", "നീല ഗ്ലാസ്");
  L.add("Plum Orbit", "പ്ലം ഭ്രമണപഥം");
  L.add("Blue Topo", "നീല രൂപരേഖ");
  L.add("Charcoal Ribbon", "കരി റിബൺ");
  L.add("Sand Arch", "മണൽ കമാനം");
  L.add("Olive Topo", "ഒലീവ് രൂപരേഖ");
  L.add("Graphite Grid", "ഗ്രാഫൈറ്റ് വല");
  L.add("Teal Ripple", "ടീൽ ചുളിവ്");
  L.add("Jaali Shade", "ജാലി നിഴൽ");
  L.add("Carbon Weave", "കാർബൺ നെയ്ത്ത്");
  L.add("Marble Orb", "മാർബിൾ ഗോളം");
  L.add("Slate Dunes", "സ്ലേറ്റ് മണൽക്കൂനകൾ");
  L.add("Dune Horizon", "മണൽ ചക്രവാളം");
  L.add("Obsidian Arch", "ഒബ്സിഡിയൻ കമാനം");
  L.add("Sand Ripple", "മണൽ ചുളിവ്");

 }
}
