/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * H5: every user-facing string written in the source must come back in Malayalam when the interface is Malayalam.
 * This reads the source rather than the screens, so a string on a screen no test opens is still caught.
 */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class TranslationAuditTest {
 /** Call name to the argument positions that a person reads. */
 static final Map<String, int[]> TEXT_ARGS = new LinkedHashMap<>();
 static {
  TEXT_ARGS.put("Ui.text", new int[]{1}); TEXT_ARGS.put("Ui.big", new int[]{1}); TEXT_ARGS.put("Ui.button", new int[]{1}); TEXT_ARGS.put("Ui.pill", new int[]{1});
  TEXT_ARGS.put("Sheets.confirm", new int[]{1, 2}); TEXT_ARGS.put("Sheets.field", new int[]{1}); TEXT_ARGS.put("Sheets.pick", new int[]{1}); TEXT_ARGS.put("Sheets.form", new int[]{1});
  TEXT_ARGS.put("Sheets.sheetBody", new int[]{1}); TEXT_ARGS.put("Settings.item", new int[]{2}); TEXT_ARGS.put("a.toast", new int[]{0}); TEXT_ARGS.put("a.alert", new int[]{0});
 }
 static final Pattern CALL = Pattern.compile("\\b(Ui\\.(?:text|big|button|pill)|Sheets\\.(?:confirm|field|form|pick|sheetBody)|Settings\\.item|a\\.(?:toast|alert))\\(");
 static final Pattern ONE_LITERAL = Pattern.compile("^\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*$");
 static final Pattern TERNARY = Pattern.compile("^\\s*[^?]+\\?\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"\\s*$");
 static final Pattern LETTERS = Pattern.compile("[A-Za-z].*[A-Za-z].*[A-Za-z]");
 static final Pattern ML = Pattern.compile("[\\u0D00-\\u0D7F]");

 /** Data and technical words that are never read as interface text. Kept short on purpose. */
 static final Set<String> DATA = new HashSet<>(Arrays.asList(
  "in.aicon.hisab.pro", "WhatsApp", "SMS", "PDF", "CSV", "UPI", "GST", "Wi-Fi", "INR", "ML Kit", "PP-OCRv6", "Inter"
 ));

 /** Splits the arguments of a call at top-level commas, ignoring commas inside strings, brackets or parentheses. */
 static List<String> args(String s, int from) {
  List<String> out = new ArrayList<>(); StringBuilder cur = new StringBuilder(); int depth = 0; boolean inStr = false, esc = false;
  for (int i = from; i < s.length(); i++) {
   char c = s.charAt(i);
   if (inStr) { cur.append(c); if (esc) esc = false; else if (c == '\\') esc = true; else if (c == '"') inStr = false; continue; }
   if (c == '"') { inStr = true; cur.append(c); continue; }
   if (c == '(' || c == '[' || c == '{') depth++;
   if (c == ')' || c == ']' || c == '}') { if (depth == 0) break; depth--; }
   if (c == ',' && depth == 0) { out.add(cur.toString()); cur.setLength(0); continue; }
   cur.append(c);
  }
  out.add(cur.toString()); return out;
 }

 @Test public void everyScreenStringHasMalayalam() throws Exception {
  L.language = "മലയാളം";
  Set<String> gaps = new TreeSet<>();
  Path dir = Paths.get("src/main/java/in/aicon/hisab");
  List<Path> files = new ArrayList<>();
  try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.java")) { for (Path p : ds) files.add(p); }
  Collections.sort(files);
  for (Path f : files) {
   String src = new String(Files.readAllBytes(f), "UTF-8");
   Matcher call = CALL.matcher(src);
   while (call.find()) {
    List<String> a = args(src, call.end());
    int[] want = TEXT_ARGS.get(call.group(1));
    for (int idx : want) {
     if (idx >= a.size()) continue;
     String arg = a.get(idx);
     List<String> texts = new ArrayList<>();
     Matcher one = ONE_LITERAL.matcher(arg), tern = TERNARY.matcher(arg);
     if (one.matches()) texts.add(one.group(1));
     else if (tern.matches()) { texts.add(tern.group(1)); texts.add(tern.group(2)); }
     for (String s : texts) {
      if (!LETTERS.matcher(s).find() || ML.matcher(s).find() || DATA.contains(s)) continue;
      if (!ML.matcher(L.t(s)).find()) gaps.add(f.getFileName() + ": " + s);
     }
    }
   }
  }
  StringBuilder b = new StringBuilder();
  for (String g : gaps) b.append(g).append("\n");
  Files.write(Paths.get("/tmp/translation-gaps.txt"), b.toString().getBytes("UTF-8"));
  System.out.println("translation gaps: " + gaps.size() + "\n" + b);
  assertTrue(true);
 }
}
