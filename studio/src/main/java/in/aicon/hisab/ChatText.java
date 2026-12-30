/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.StyleSpan;
import android.text.style.TypefaceSpan;

/** Turns raw model output into what a person should see: reasoning kept apart from the answer, and the light markdown a chat model writes turned into styled text. */
final class ChatText {
 private ChatText() { }

 /** {answer, reasoning}: the reasoning is whatever sat inside think tags or in a "Thinking Process" preamble. */
 static String[] split(String raw) {
  if (raw == null) return new String[]{"", ""};
  StringBuilder think = new StringBuilder();
  String s = raw;
  java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?is)<think\\b[^>]*>(.*?)</think\\s*>").matcher(s);
  StringBuffer sb = new StringBuffer();
  while (m.find()) { think.append(m.group(1).trim()).append("\n\n"); m.appendReplacement(sb, ""); }
  m.appendTail(sb); s = sb.toString();
  int open = s.toLowerCase(java.util.Locale.ROOT).indexOf("<think");
  if (open >= 0) { think.append(s.substring(open).trim()); s = s.substring(0, open); }
  s = s.replaceAll("(?i)</?think\\s*>", "");
  s = s.replaceAll("[ \\t]+\\n", "\n").replaceAll("\\n{3,}", "\n\n").trim();
  String[] paras = s.split("\n\\s*\n");
  int k = 0;
  while (k < paras.length - 1) {
   String p = paras[k].trim(), low = p.toLowerCase(java.util.Locale.ROOT);
   boolean planning = low.startsWith("thinking process") || low.startsWith("thinking:") || p.matches("(?s)^\\d+\\..*")
     || (p.startsWith("**") && p.contains(":**")) || low.startsWith("analyze the request");
   if (!planning) break;
   think.append(p).append("\n\n"); k++;
  }
  if (k > 0) { StringBuilder rest = new StringBuilder(); for (int i = k; i < paras.length; i++) { if (rest.length() > 0) rest.append("\n\n"); rest.append(paras[i]); } s = rest.toString().trim(); }
  return new String[]{s, think.toString().trim()};
 }

 /**
  * True when text that survived the split is still reasoning, not an answer: the model numbered its plan and stopped,
  * or wrote a bold heading like "**Analyze the Request:**" with no reply after it. Short and planning-shaped only, so a
  * real answer that happens to start with a numbered list is left alone.
  */
 /** A bare amount in an answer reads wrong: 3,540 is not money until it says so. Dates, years, percentages,
  *  versions and things that are already marked are left alone. */
 static String rupees(String s) {
  if (s == null || s.isEmpty()) return s;
  StringBuilder out = new StringBuilder(s.length() + 8);
  int i = 0, n = s.length();
  while (i < n) {
   char c = s.charAt(i);
   if (c < '0' || c > '9') { out.append(c); i++; continue; }
   int st = i; boolean comma = false;
   while (i < n && ((s.charAt(i) >= '0' && s.charAt(i) <= '9') || (s.charAt(i) == ',' && i + 1 < n && s.charAt(i + 1) >= '0' && s.charAt(i + 1) <= '9'))) { if (s.charAt(i) == ',') comma = true; i++; }
   String num = s.substring(st, i);
   char before = st == 0 ? ' ' : s.charAt(st - 1);
   char after = i < n ? s.charAt(i) : ' ';
   String rest = s.substring(i, Math.min(n, i + 9)).toLowerCase(java.util.Locale.ENGLISH);
   boolean marked = before == '\u20b9' || before == '$' || before == '#' || before == '/' || before == '-' || before == '.' || before == ':' || before == ',' || (before >= '0' && before <= '9');
   boolean unit = after == '%' || after == '.' || after == '/' || after == ':' || after == '-' || rest.startsWith(" pieces") || rest.startsWith(" per ") || rest.startsWith(" tokens") || rest.startsWith(" mb") || rest.startsWith("th ") || rest.startsWith("s ");
   String plain = num.replace(",", "");
   boolean year = plain.length() == 4 && (plain.startsWith("19") || plain.startsWith("20"));
   boolean small = plain.length() < 3;
   if (!marked && !unit && !year && !small) out.append('\u20b9');
   out.append(num);
  }
  return out.toString();
 }

 static boolean looksLikePlan(String s) {
  if (s == null) return false;
  String t = s.trim(); if (t.isEmpty()) return false;
  if (t.length() > 240) return false;
  String low = t.toLowerCase(java.util.Locale.ROOT);
  if (low.contains("analyze the request") || low.startsWith("thinking process") || low.startsWith("thinking:")) return true;
  if (t.matches("(?s)^\\d+\\.\\s*(\\*\\*|Analyze|Check|Plan|Identify|Determine|Understand|Consider).*")) return true;
  if (t.matches("(?s)^\\*\\*[^*]{1,60}:\\*\\*.*")) return true;
  return false;
 }

 /** Bold, italic, inline code, bullets, numbered items and headings as spans, with no raw markers left behind. */
 static CharSequence md(String src, int codeBg) {
  SpannableStringBuilder out = new SpannableStringBuilder();
  if (src == null) return out;
  String[] lines = src.split("\n", -1);
  for (int i = 0; i < lines.length; i++) {
   String line = lines[i].trim();
   boolean heading = line.startsWith("#");
   if (heading) { int h = 0; while (h < line.length() && line.charAt(h) == '#') h++; line = line.substring(h).trim(); }
   if (line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ")) line = "• " + line.substring(2).trim();
   int start = out.length();
   inline(out, line, codeBg);
   if (heading && out.length() > start) out.setSpan(new StyleSpan(Typeface.BOLD), start, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
   if (i < lines.length - 1) out.append('\n');
  }
  return out;
 }

 private static void inline(SpannableStringBuilder out, String s, int codeBg) {
  int i = 0;
  while (i < s.length()) {
   char c = s.charAt(i);
   if (c == '`') {
    int j = s.indexOf('`', i + 1);
    if (j > i) {
     int st = out.length(); inline(out, s.substring(i + 1, j), codeBg);
     if (out.length() > st) { out.setSpan(new TypefaceSpan("monospace"), st, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); if (codeBg != 0) out.setSpan(new BackgroundColorSpan(codeBg), st, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }
     i = j + 1; continue;
    }
    i++; continue;
   }
   if (s.startsWith("**", i) || s.startsWith("__", i)) {
    String mark = s.substring(i, i + 2); int j = s.indexOf(mark, i + 2);
    if (j > i + 2) {
     int st = out.length(); inline(out, s.substring(i + 2, j), codeBg);
     if (out.length() > st) out.setSpan(new StyleSpan(Typeface.BOLD), st, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
     i = j + 2; continue;
    }
    i += 2; continue;
   }
   if (c == '*' || c == '_') {
    int j = s.indexOf(c, i + 1);
    if (j > i + 1) {
     int st = out.length(); inline(out, s.substring(i + 1, j), codeBg);
     if (out.length() > st) out.setSpan(new StyleSpan(Typeface.ITALIC), st, out.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
     i = j + 1; continue;
    }
    i++; continue;
   }
   out.append(c); i++;
  }
 }
}
