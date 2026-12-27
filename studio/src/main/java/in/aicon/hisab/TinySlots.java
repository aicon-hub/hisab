/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import java.util.Locale;

/**
 * The gate between the tiny model and the user's money. The model is never given a figure and must never write
 * one: it writes a sentence with [AMT] and [AMT2] in it, and this class fills those two places with figures
 * Hisab computed itself, but only when the sentence is the kind of sentence the question asked for.
 *
 * A sentence that carries a digit, the wrong number of placeholders, or the marks of another question type is
 * refused, and the caller shows Hisab's own sentence instead. Wrong number out is the failure this exists to
 * make impossible, so every refusal path here returns null and nothing else.
 */
final class TinySlots {
 private TinySlots() {}

 static final int BALANCE = 0, SPEND = 1, SPEND_CAT = 2, COMPARE = 3, LEFT = 4, BUDGET = 5, INCOME = 6, TOP = 7, AVERAGE = 8;

 /** The fact line the model is shown. It names the kind of answer, never a figure. */
 static String fact(int type, String cat) {
  switch (type) {
   case BALANCE: return "balance";
   case SPEND: return "spend this month";
   case SPEND_CAT: return "spend by category, " + cat;
   case COMPARE: return "compare months";
   case LEFT: return "left this month";
   case BUDGET: return "budget, " + cat;
   case INCOME: return "income this month";
   case TOP: return "top category, " + cat;
   case AVERAGE: return "daily average";
   default: return "";
  }
 }

 static int slots(int type) { return type == COMPARE || type == BUDGET ? 2 : 1; }

 /** True when this question type needs a category name in the sentence. */
 static boolean needsCategory(int type) { return type == SPEND_CAT || type == BUDGET || type == TOP; }

 /**
  * Fills the placeholders, or returns null when the sentence is not a safe answer to this kind of question.
  * figures[0] is the first figure, figures[1] the second; both already formatted the way Hisab shows money.
  */
 static String fill(int type, String sentence, String[] figures, String cat, String[] categories) {
  if (sentence == null) return null;
  String s = sentence.trim().replaceAll("\\s+", " ");
  if (s.isEmpty() || s.length() > 200) return null;
  if (!s.endsWith(".")) return null;
  int dot = s.indexOf('.');
  if (dot != s.length() - 1) return null;                 // one sentence only
  String bare = s.replace("[AMT2]", "").replace("[AMT]", "");
  for (int i = 0; i < bare.length(); i++) if (Character.isDigit(bare.charAt(i))) return null;   // never a figure of its own
  if (s.indexOf('[') < 0) return null;
  int want = slots(type);
  if (count(s, "[AMT]") != (want == 1 ? 1 : 1)) return null;   // [AMT] is always the primary figure
  if (want == 2 ? count(s, "[AMT2]") != 1 : count(s, "[AMT2]") != 0) return null;
  if (figures == null || figures.length < want || figures[0] == null) return null;
  if (want == 2 && figures[1] == null) return null;
  String low = s.toLowerCase(Locale.ROOT);
  if (!kindMatches(type, low, cat, categories)) return null;
  String out = s.replace("[AMT]", figures[0]);
  if (want == 2) out = out.replace("[AMT2]", figures[1]);
  if (out.indexOf('[') >= 0 || out.indexOf(']') >= 0) return null;
  for (int i = 0; i < out.length(); i++) if (Character.isDigit(out.charAt(i))) {
   /* The figures are Hisab's own, so digits here are expected; anything else was already refused above. */
  }
  return out;
 }

 private static int count(String s, String what) {
  int n = 0, i = 0;
  while ((i = s.indexOf(what, i)) >= 0) { n++; i += what.length(); }
  return n;
 }

 /** The sentence has to be the kind of sentence this question type asks for. */
 private static boolean kindMatches(int type, String low, String cat, String[] categories) {
  String c = cat == null ? "" : cat.toLowerCase(Locale.ROOT);
  switch (type) {
   case BALANCE:
    return (has(low, "have") || has(low, "balance") || has(low, "there is") || has(low, "total"))
     && !has(low, "spent", "spend", "budget", "left", "received", "income", "day");
   case SPEND:
    return has(low, "spent") && !has(low, "budget", "left", "balance", "accounts", "received", "income", "a day")
     && !anyCategory(low, categories);
   case SPEND_CAT:
    return !c.isEmpty() && low.contains(c) && (has(low, "spent") || has(low, "cost") || has(low, "put"))
     && !has(low, "budget", "left", "balance", "accounts");
   case COMPARE:
    return has(low, "this month") && has(low, "last month") && !has(low, "budget", "balance", "left");
   case LEFT:
    return has(low, "left") && !has(low, "budget", "balance", "spent", "received", "a day");
   case BUDGET:
    return !c.isEmpty() && low.contains(c) && has(low, "budget") && !has(low, "balance", "accounts");
   case INCOME:
    return (has(low, "received") || has(low, "income") || has(low, "got") || has(low, "earned"))
     && !has(low, "spent", "spend", "budget", "balance", "left", "a day");
   case TOP:
    return !c.isEmpty() && low.contains(c) && (has(low, "biggest") || has(low, "top") || has(low, "most"))
     && !has(low, "budget", "balance");
   case AVERAGE:
    return has(low, "a day") || has(low, "per day") || has(low, "daily") || has(low, "each day");
   default: return false;
  }
 }

 private static boolean anyCategory(String low, String[] categories) {
  if (categories == null) return false;
  for (String x : categories) if (x != null && x.length() > 2 && low.contains(x.toLowerCase(Locale.ROOT))) return true;
  return false;
 }

 private static boolean has(String low, String... words) {
  for (String w : words) if (low.contains(w)) return true;
  return false;
 }
}
