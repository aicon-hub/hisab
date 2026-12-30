/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Which entry does he mean. A delete or a change spoken in the chat has to land on one row, and guessing is worse
 * than asking, so this either names exactly one entry or hands back the ones that could be it.
 *
 * Signals, strongest first: an amount that only one entry has, a note word that only one entry has, a day the
 * message names, and a word that several entries share. Anything under the bar is not a match: the chat asks
 * instead of picking.
 */
final class EntryFinder {
 private EntryFinder() { }

 /** Words that say what to do or which one, never what it was: they must not count as a note match. */
 private static final Set<String> NOISE = new HashSet<>(Arrays.asList(
  "delete", "remove", "erase", "change", "edit", "update", "correct", "fix", "undo", "cancel",
  "the", "that", "this", "one", "ones", "entry", "entries", "item", "record", "row", "it", "its",
  "last", "latest", "previous", "recent", "first", "to", "for", "from", "of", "in", "on", "at",
  "my", "me", "a", "an", "and", "please", "amount", "rupees", "rupee", "rs", "paid", "spent",
  "kalayu", "kalayuka", "ozhivakku", "maattu", "maattuka", "thiruthu", "avasanathe", "avasanam",
  "ഒഴിവാക്ക", "കളയ", "മാറ്റ", "തിരുത്ത", "അവസാന", "അവസാനത്തെ", "നീക്ക", "ഡിലീറ്റ്"));

 /** Below this a match is a coincidence, not an identification. */
 static final int BAR = 3;

 /** The entries this message could mean, best first. Empty when nothing clears the bar. */
 static List<Store.Tx> find(List<Store.Tx> pool, String message, LocalDate today) {
  List<Store.Tx> out = new ArrayList<>();
  if (pool == null || pool.isEmpty() || message == null) return out;
  String low = message.toLowerCase(Locale.ROOT);
  long[] money = amounts(message);
  LocalDate day = dayHint(low, today);
  /* A day the message names is a filter, not a hint: "the petrol from yesterday" must not reach today's petrol. */
  if (day != null) {
   List<Store.Tx> onDay = new ArrayList<>();
   for (Store.Tx t : pool) if (day.toString().equals(t.day)) onDay.add(t);
   if (onDay.isEmpty()) return out;
   pool = onDay;
  }
  /* "the last entry" names one; "last week" is a period and must not be read as "the newest". */
  boolean newest = low.matches(".*\\b(last|latest|previous|recent)\\s+(entry|entries|one|item|record|transaction|txn)\\b.*")
   || low.matches(".*\\b(avasanathe|അവസാന\\w*)\\b.*");
  List<String> words = words(low);
  int[] score = new int[pool.size()];
  for (int i = 0; i < pool.size(); i++) {
   Store.Tx t = pool.get(i);
   String note = t.note == null ? "" : t.note.toLowerCase(Locale.ROOT);
   for (long m : money) if (m > 0 && m == t.amount) score[i] += 4;
   if (day != null && day.toString().equals(t.day)) score[i] += 2;
   for (String w : words) {
    if (!note.contains(w)) continue;
    int shared = 0;
    for (Store.Tx o : pool) if (o.note != null && o.note.toLowerCase(Locale.ROOT).contains(w)) shared++;
    /* A word only one entry carries names it; a word half the ledger carries says almost nothing. */
    if (shared == 1) score[i] += 3; else if (shared <= 3) score[i] += 1;
   }
  }
  /* "the last one" is a real instruction, not a guess: only the newest entry can answer it. */
  if (newest && !pool.isEmpty()) {
   Store.Tx top = pool.get(0);
   for (int i = 1; i < pool.size(); i++) if (pool.get(i).day.compareTo(top.day) >= 0) top = pool.get(i);
   out.add(top);
   return out;
  }
  int best = 0;
  for (int s : score) best = Math.max(best, s);
  /* Any real signal is enough to offer the entries; no signal at all means ask, never pick. */
  if (best <= 0) return out;
  for (int i = 0; i < pool.size(); i++) if (score[i] == best) out.add(pool.get(i));
  return out;
 }

 /** Every money amount in the message, in paise. */
 static long[] amounts(String message) {
  if (message == null) return new long[0];
  java.util.regex.Matcher m = java.util.regex.Pattern
   .compile("(?<![a-zA-Z0-9.-])([0-9][0-9,]*(?:\\.[0-9]{1,2})?)(?![0-9])").matcher(message);
  List<Long> vals = new ArrayList<>();
  while (m.find()) {
   long v = Ledger.parse(m.group(1).replace(",", ""));
   if (v > 0) vals.add(v);
  }
  long[] a = new long[vals.size()];
  for (int i = 0; i < a.length; i++) a[i] = vals.get(i);
  return a;
 }

 /** The day the message points at, or null. */
 static LocalDate dayHint(String low, LocalDate today) {
  if (low == null) return null;
  if (low.matches(".*\\b(yesterday|innale|ഇന്നലെ)\\b.*")) return today.minusDays(1);
  if (low.matches(".*\\b(today|innu|ഇന്ന്)\\b.*")) return today;
  if (low.matches(".*\\b(day before yesterday|munnanale|മിനിഞ്ഞാന്ന്)\\b.*")) return today.minusDays(2);
  java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(20[0-9]{2}-[0-9]{2}-[0-9]{2})\\b").matcher(low);
  if (m.find()) { try { return LocalDate.parse(m.group(1)); } catch (Exception ignored) { } }
  return null;
 }

 /** The words worth matching on: three letters or more, and none of the ones that only say what to do. */
 static List<String> words(String low) {
  List<String> out = new ArrayList<>();
  if (low == null) return out;
  for (String w : low.replaceAll("[^\\p{L}\\p{N} ]", " ").split("\\s+")) {
   if (w.length() < 3 || NOISE.contains(w)) continue;
   if (w.matches("[0-9]+")) continue;
   if (!out.contains(w)) out.add(w);
  }
  return out;
 }

 /** The new amount in a change, which is the one amount in the message that is not the entry's own. */
 static long newAmount(String message, Store.Tx target) {
  long[] all = amounts(message);
  for (long v : all) if (target == null || v != target.amount) return v;
  return 0;
 }
}
