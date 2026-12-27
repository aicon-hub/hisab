/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.*;
import java.util.regex.*;

/** Reads amount, category and setting out of a command. A port of hisab-brain's slot_extract.py (rule based, runs on the phone). Money is integer paise. */
final class BrainSlots {
 private BrainSlots() { }

 static final class Slots { long amountPaise = -1; String category, setting, value; }

 private static final String[][] CATS = {{"food", "food", "ഭക്ഷണം"}, {"tea", "tea", "ചായ"}, {"travel", "travel", "യാത്ര"}, {"bills", "bills", "ബില്ല്"}, {"groceries", "groceries", "പലചരക്ക്"}, {"fuel", "fuel", "പെട്രോൾ"}, {"rent", "rent", "വാടക"}, {"medicine", "medicine", "മരുന്ന്"}};
 private static final String[] CAT_STEM = {"ഭക്ഷ", "ചായ", "യാത്ര", "ബില്ല", "പലചര", "പെട്ര", "വാടക", "മരുന്ന്"};
 private static final String[][] SETTING_KEYS = {{"dark", "theme", "dark"}, {"light", "theme", "light"}, {"motion", "reduce_motion", "on"}, {"malayalam", "language", "ml"}};
 private static final String[][] SETTING_FORMS = {{"dark theme", "theme", "dark"}, {"light theme", "theme", "light"}, {"reduce motion", "reduce_motion", "on"}, {"malayalam", "language", "ml"}, {"മലയാളം", "language", "ml"}, {"ഡാർക്ക് തീം", "theme", "dark"}, {"ലൈറ്റ് തീം", "theme", "light"}, {"ആനിമേഷൻ കുറയ്ക്കുക", "reduce_motion", "on"}};
 private static final String[][] SETTING_ML_STEM = {{"ഡാർക്", "theme", "dark"}, {"ലൈറ്റ്", "theme", "light"}, {"ആനിമേഷ", "reduce_motion", "on"}, {"മലയാള", "language", "ml"}};
 private static final String[][] SETTING_ML_WORDS = {{"ഡാർക്ക്", "theme", "dark"}, {"ലൈറ്റ്", "theme", "light"}, {"ആനിമേഷൻ", "reduce_motion", "on"}, {"മലയാളം", "language", "ml"}};
 private static final Object[][] NUMWORDS = {{"four ninety nine", 499}, {"twelve hundred", 1200}, {"five thousand", 5000}, {"one twenty", 120}, {"two fifty", 250}, {"forty five", 45}, {"twenty", 20}, {"sixty", 60},
  {"നാനൂറ്റി തൊണ്ണൂറ്റിയൊമ്പത്", 499}, {"ആയിരത്തിയിരുനൂറ്", 1200}, {"അയ്യായിരം", 5000}, {"നൂറ്റിയിരുപത്", 120}, {"ഇരുനൂറ്റിയമ്പത്", 250}, {"നാൽപ്പത്തിയഞ്ച്", 45}, {"ഇരുപത്", 20}, {"അറുപത്", 60}};
 private static final Pattern GAP = Pattern.compile("(?<=\\d)\\s+(?=\\d)"), AMOUNT = Pattern.compile("₹?\\s*(\\d+)");

 private static double cutoff(String w) { return w.length() <= 3 ? 1.0 : (w.length() <= 5 ? 0.75 : 0.72); }
 private static boolean fuzzyWord(List<String> words, String target) { double c = cutoff(target); for (String w : words) if (SeqMatch.ratio(w, target) >= c) return true; return false; }
 private static boolean fuzzyWindow(String despaced, String target) {
  double c = cutoff(target), best = 0; int n = target.length();
  for (int k = n - 1; k <= n + 1; k++) {
   if (k < 2 || k > despaced.length()) continue;
   for (int i = 0; i + k <= despaced.length(); i++) { double r = SeqMatch.ratio(despaced.substring(i, i + k), target); if (r > best) best = r; if (best >= c) return true; }
  }
  return best >= c;
 }
 private static boolean ascii(String s) { for (int i = 0; i < s.length(); i++) if (s.charAt(i) > 127) return false; return true; }

 static Slots extract(String text) {
  String repaired = GAP.matcher(text == null ? "" : text).replaceAll("");
  String t = " " + repaired.toLowerCase(Locale.ROOT) + " ";
  List<String> words = new ArrayList<>(); for (String w : t.trim().split("\\s+")) if (!w.isEmpty()) words.add(w);
  String despaced = String.join("", words);
  Slots s = new Slots();
  Matcher m = AMOUNT.matcher(t);
  if (m.find()) { try { s.amountPaise = Math.multiplyExact(Long.parseLong(m.group(1)), 100L); } catch (RuntimeException e) { s.amountPaise = -1; } }
  else amountFromWords(t, despaced, s);
  category(t, words, despaced, s); setting(t, words, despaced, s);
  return s;
 }

 private static void amountFromWords(String t, String despaced, Slots s) {
  for (Object[] f : NUMWORDS) if (t.contains((String) f[0])) { s.amountPaise = (int) f[1] * 100L; return; }
  double best = 0; int bv = -1;
  for (Object[] f : NUMWORDS) {
   String g = ((String) f[0]).replace(" ", ""); if (g.length() < 5) continue; int n = g.length();
   for (int k = n - 1; k <= n + 1; k++) for (int i = 0; i + k <= despaced.length(); i++) { double r = SeqMatch.ratio(despaced.substring(i, i + k), g); if (r > best) { best = r; bv = (int) f[1]; } }
  }
  if (best >= 0.8) s.amountPaise = bv * 100L;
 }

 private static void category(String t, List<String> words, String despaced, Slots s) {
  for (String[] c : CATS) for (int i = 1; i < c.length; i++) if (t.contains(c[i])) { s.category = c[0]; return; }
  for (int ci = 0; ci < CATS.length; ci++) {
   String[] c = CATS[ci];
   if (t.contains(CAT_STEM[ci])) { s.category = c[0]; return; }
   for (int i = 1; i < c.length; i++) if (ascii(c[i]) && fuzzyWord(words, c[i])) { s.category = c[0]; return; }
   for (int i = 1; i < c.length; i++) if (!ascii(c[i]) && fuzzyWord(words, c[i])) { s.category = c[0]; return; }
   for (int i = 1; i < c.length; i++) if (ascii(c[i]) && c[i].length() >= 4 && fuzzyWindow(despaced, c[i])) { s.category = c[0]; return; }
  }
 }

 private static boolean put(Slots s, String[] f) { s.setting = f[1]; s.value = f[2]; return true; }

 private static void setting(String t, List<String> words, String despaced, Slots s) {
  for (String[] f : SETTING_FORMS) if (t.contains(f[0])) { put(s, f); return; }
  for (String[] f : SETTING_ML_STEM) if (t.contains(f[0])) { put(s, f); return; }
  for (String[] f : SETTING_KEYS) if (despaced.contains(f[0]) || fuzzyWord(words, f[0]) || fuzzyWindow(despaced, f[0])) { put(s, f); return; }
  for (String[] f : SETTING_ML_WORDS) if (fuzzyWord(words, f[0])) { put(s, f); return; }
 }
}
