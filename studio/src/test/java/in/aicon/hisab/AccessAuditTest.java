/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** H4: every control a finger can hit must announce something. Prints the gaps so the work is countable. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class AccessAuditTest {

 static boolean labelled(View v) {
  CharSequence d = v.getContentDescription();
  if (d != null && d.toString().trim().length() > 0) return true;
  if (v instanceof TextView) { CharSequence t = ((TextView) v).getText(); if (t != null && t.toString().trim().length() > 0) return true; return v instanceof android.widget.EditText; }
  /* A row that holds its own words reads them out, so a clickable group counts when a child speaks. */
  if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) if (labelled(g.getChildAt(i))) return true; }
  return false;
 }

 static void walk(View v, String where, List<String> out) {
  if ((v.isClickable() || v.hasOnClickListeners()) && !labelled(v)) {
   String tag = v.getTag() == null ? "" : String.valueOf(v.getTag());
   out.add(where + ": " + v.getClass().getSimpleName() + (tag.isEmpty() ? "" : " tag=" + tag) + " " + v.getWidth() + "x" + v.getHeight());
  }
  if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), where, out); }
 }

 static List<String> screen(MainActivity a, String name) {
  List<String> out = new ArrayList<>(); walk(a.getWindow().getDecorView(), name, out); return out;
 }

 @Test public void printTheUnlabelledControls() throws Exception {
  MainActivity a = ShotTest.start(false);
  Map<String, List<String>> all = new LinkedHashMap<>();
  for (int t = 0; t < 5; t++) { final int tab = t; a.showTab(tab, false); org.robolectric.shadows.ShadowLooper.idleMainLooper(); all.put("tab" + t, screen(a, "tab" + t)); }
  ChatPage.LOG.clear(); ChatPage.open(a); org.robolectric.shadows.ShadowLooper.idleMainLooper(); all.put("chat", screen(a, "chat"));
  a.closeAll(); EntrySheet.open(a, "expense", null); org.robolectric.shadows.ShadowLooper.idleMainLooper(); all.put("entry", screen(a, "entry"));
  int total = 0; StringBuilder b = new StringBuilder();
  for (Map.Entry<String, List<String>> e : all.entrySet()) { total += e.getValue().size(); b.append(e.getKey()).append(": ").append(e.getValue().size()).append("\n"); for (String s : e.getValue()) b.append("   ").append(s).append("\n"); }
  b.append("total unlabelled: ").append(total);
  java.nio.file.Files.write(java.nio.file.Paths.get("/tmp/access-gaps.txt"), b.toString().getBytes("UTF-8"));
  System.out.println(b);
  /* The dock and the chat composer are the ones his brief names; they must stay covered. */
  assertEquals("every control must announce something: " + b, 0, total);
 }
}
