/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.*;

/**
 * Reads an amount said in words, for voice typing that returns "ചായ ഇരുപത് രൂപ" or "lunch one fifty" instead of digits.
 * Malayalam number words (joined or separated) and plain English words. Used only when the text has no digits.
 */
final class SpokenNumber {
 private SpokenNumber() { }

 /** The amount found and the text left after removing the number words and any "rupees" word. Null when there is no number word. */
 static final class Hit { long amount; String rest; }

 private static final Map<String, Long> ML = new HashMap<>();
 private static final Map<String, Long> EN = new HashMap<>();
 private static final List<String> ML_KEYS;

 private static void ml(long v, String... forms) { for (String f : forms) ML.put(norm(f), v); }

 static {
  ml(1, "ഒന്ന്"); ml(2, "രണ്ട്"); ml(3, "മൂന്ന്"); ml(4, "നാല്"); ml(5, "അഞ്ച്"); ml(6, "ആറ്"); ml(7, "ഏഴ്"); ml(8, "എട്ട്"); ml(9, "ഒമ്പത്", "ഒൻപത്");
  ml(10, "പത്ത്"); ml(11, "പതിനൊന്ന്"); ml(12, "പന്ത്രണ്ട്"); ml(13, "പതിമൂന്ന്"); ml(14, "പതിനാല്"); ml(15, "പതിനഞ്ച്"); ml(16, "പതിനാറ്"); ml(17, "പതിനേഴ്"); ml(18, "പതിനെട്ട്"); ml(19, "പത്തൊമ്പത്", "പത്തൊൻപത്");
  tens(20, "ഇരുപത്"); tens(30, "മുപ്പത്"); tens(40, "നാല്പത്", "നാൽപ്പത്", "നാല്പ്പത്", "നാൽപത്"); tens(50, "അമ്പത്", "അൻപത്"); tens(60, "അറുപത്"); tens(70, "എഴുപത്"); tens(80, "എൺപത്"); tens(90, "തൊണ്ണൂറ്");
  hundreds(100, "നൂറ്"); hundreds(200, "ഇരുനൂറ്", "ഇരുന്നൂറ്"); hundreds(300, "മുന്നൂറ്"); hundreds(400, "നാനൂറ്", "നാന്നൂറ്"); hundreds(500, "അഞ്ഞൂറ്"); hundreds(600, "അറുനൂറ്", "അറുന്നൂറ്"); hundreds(700, "എഴുനൂറ്", "എഴുന്നൂറ്"); hundreds(800, "എണ്ണൂറ്");
  ml(900, "തൊള്ളായിരം", "തൊള്ളായിരത്തി");
  thousands(1000, "ആയിരം"); thousands(2000, "രണ്ടായിരം"); thousands(3000, "മൂവായിരം"); thousands(4000, "നാലായിരം"); thousands(5000, "അയ്യായിരം"); thousands(6000, "ആറായിരം"); thousands(7000, "ഏഴായിരം"); thousands(8000, "എണ്ണായിരം");
  thousands(9000, "ഒമ്പതിനായിരം", "ഒൻപതിനായിരം"); thousands(10000, "പതിനായിരം");
  String[][] en = {{"one", "1"}, {"two", "2"}, {"three", "3"}, {"four", "4"}, {"five", "5"}, {"six", "6"}, {"seven", "7"}, {"eight", "8"}, {"nine", "9"}, {"ten", "10"}, {"eleven", "11"}, {"twelve", "12"}, {"thirteen", "13"}, {"fourteen", "14"}, {"fifteen", "15"}, {"sixteen", "16"}, {"seventeen", "17"}, {"eighteen", "18"}, {"nineteen", "19"},
   {"twenty", "20"}, {"thirty", "30"}, {"forty", "40"}, {"fifty", "50"}, {"sixty", "60"}, {"seventy", "70"}, {"eighty", "80"}, {"ninety", "90"}};
  for (String[] p : en) EN.put(p[0], Long.parseLong(p[1]));
  String[][] mg = {{"onnu", "1"}, {"randu", "2"}, {"moonnu", "3"}, {"munnu", "3"}, {"naalu", "4"}, {"anchu", "5"}, {"aaru", "6"}, {"ezhu", "7"}, {"ettu", "8"}, {"ombathu", "9"}, {"pathu", "10"}, {"irupathu", "20"}, {"muppathu", "30"}, {"nalpathu", "40"}, {"ampathu", "50"}, {"anpathu", "50"}, {"arupathu", "60"}, {"ezhupathu", "70"}, {"enpathu", "80"}, {"thonnooru", "90"}, {"nooru", "100"}, {"irunooru", "200"}, {"munnooru", "300"}, {"naanooru", "400"}, {"anjooru", "500"}, {"aayiram", "1000"}, {"ayiram", "1000"}, {"randayiram", "2000"}, {"moonnayiram", "3000"}, {"anchayiram", "5000"}, {"pathinaayiram", "10000"}};
  for (String[] p : mg) EN.put(p[0], Long.parseLong(p[1]));
  ml(0, "യ");
  for (String[] g : new String[][]{{"അമ്പത്", "യമ്പത്"}, {"അൻപത്", "യൻപത്"}, {"ഇരുപത്", "യിരുപത്"}, {"എഴുപത്", "യെഴുപത്"}, {"എൺപത്", "യെൺപത്"}, {"അറുപത്", "യറുപത്"}}) ml(ML.get(norm(g[0])), g[1]);
  addGlides();
  List<String> keys = new ArrayList<>(ML.keySet()); keys.sort((x, y) -> y.length() - x.length()); ML_KEYS = keys;
 }

 /** A joined number like ഇരുപത്തിയഞ്ച് puts a glide letter before a vowel start (അഞ്ച് becomes യഞ്ച്). Adds those spellings for 1 to 19. */
 private static void addGlides() {
  String vowels = "അആഇഈഉഊഎഏഒ"; String[] glide = {"യ", "യാ", "യി", "യീ", "യു", "യൂ", "യെ", "യേ", "യൊ"};
  for (Map.Entry<String, Long> e : new ArrayList<>(ML.entrySet())) {
   if (e.getValue() < 1 || e.getValue() > 19) continue; int at = vowels.indexOf(e.getKey().charAt(0)); if (at < 0) continue;
   ML.put(glide[at] + e.getKey().substring(1), e.getValue());
  }
 }

 private static void tens(long v, String... forms) { for (String f : forms) { ml(v, f); ml(v, f + "തി"); ml(v, f + "ത്തി"); ml(v, f + "ത്ത"); } }
 private static void hundreds(long v, String... forms) { for (String f : forms) { ml(v, f); ml(v, f + "റി"); } }
 private static void thousands(long v, String... forms) { for (String f : forms) { ml(v, f); ml(v, f.substring(0, f.length() - 1) + "ത്തി"); } }

 /** Joins and chillu letters written in two ways become one spelling, so the same word matches however the keyboard wrote it. */
 static String norm(String s) {
  return s.replace("\u200d", "").replace("\u200c", "").replace("ൻ", "ന്").replace("ൺ", "ണ്").replace("ർ", "ര്").replace("ൽ", "ല്").replace("ൾ", "ള്").replace("ൿ", "ക്");
 }

 /** The value of one token made only of number words, or -1. Fragments must cover the whole token. */
 private static long token(String t) {
  if (t.endsWith("ു")) t = t.substring(0, t.length() - 1) + "്";
  int n = t.length(); long[] best = new long[n + 1]; Arrays.fill(best, -1); best[0] = 0;
  for (int i = 0; i < n; i++) {
   if (best[i] < 0) continue;
   for (String k : ML_KEYS) if (t.startsWith(k, i)) { int j = i + k.length(); long v = best[i] + ML.get(k); if (best[j] < v) best[j] = v; }
  }
  return best[n];
 }

 static Hit find(String text) {
  if (text == null) return null;
  String[] w = norm(text).trim().split("\\s+"); StringBuilder rest = new StringBuilder();
  long total = 0, run = 0; boolean any = false, lakh = false;
  for (String raw : w) {
   String lw = raw.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}]", "");
   if (lw.isEmpty()) { rest.append(raw).append(' '); continue; }
   if (lw.startsWith("ലക്ഷം") || lw.startsWith("ലക്ഷത്തി") || lw.equals("lakh") || lw.equals("lakhs")) { total += (run == 0 ? 1 : run) * 100000; run = 0; any = true; continue; }
   if (lw.equals("hundred")) { run = (run == 0 ? 1 : run) * 100; any = true; continue; }
   if (lw.equals("thousand")) { total += (run == 0 ? 1 : run) * 1000; run = 0; any = true; continue; }
   if (lw.startsWith("രൂ") || lw.startsWith("ഉറുപ്പിക") || lw.startsWith("റുപ്പിക") || lw.equals("rupees") || lw.equals("rupee") || lw.equals("rs") || lw.equals("ruba")) { continue; }
   Long e = EN.get(lw); long v = e != null ? e : token(lw);
   if (v > 0 || (e != null)) { run += v; any = true; continue; }
   rest.append(raw).append(' ');
  }
  if (!any || total + run <= 0) return null;
  Hit h = new Hit(); h.amount = total + run; h.rest = rest.toString().trim().replaceAll("\\s+", " "); return h;
 }
}
