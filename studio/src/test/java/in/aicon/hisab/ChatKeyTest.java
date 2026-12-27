/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;

/** The case that bites him: the keyboard is up, a long answer has just been appended, and the last line must still be reachable. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class ChatKeyTest {
 static final String OUT = System.getProperty("shots", "/tmp/shots");
 static void idle() { try { org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle(); } catch (Throwable t) { } }
 static void collect(View v, java.util.List<View> out) { out.add(v); if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); } }

 @Test public void newestAnswerStaysReachableWithTheKeyboardUp() throws Exception {
  new File(OUT).mkdirs();
  ChatPage.LOG.clear();
  ChatPage.LOG.add(new String[]{"me", "What can you do in Hisab?", ""});
  ChatPage.LOG.add(new String[]{"hisab", ChatShotTest.ANSWER, ChatShotTest.NOTE});
  MainActivity a = ShotTest.start(false);
  ChatPage.open(a); idle();
  // a fresh answer arrives while the page is open
  ChatPage.LOG.add(new String[]{"hisab", ChatShotTest.ANSWER, ChatShotTest.NOTE});
  ChatPage.refresh(a); idle();
  View root = a.getWindow().getDecorView();
  int w = 1080, h = 1900;   // the window as it is with the keyboard showing
  root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
  root.layout(0, 0, w, h);
  idle();
  ScrollView sc = null; for (View v : new java.util.ArrayList<View>() {{ collect(root, this); }}) if (v instanceof ScrollView) sc = (ScrollView) v;
  java.util.List<View> all = new java.util.ArrayList<>(); collect(root, all);
  for (View v : all) if (v instanceof ScrollView) sc = (ScrollView) v;
  int max = 0, sy = 0, childH = 0, vpH = 0;
  if (sc != null && sc.getChildCount() > 0) { View c = sc.getChildAt(0); max = Math.max(0, c.getHeight() - (sc.getHeight() - sc.getPaddingTop() - sc.getPaddingBottom())); sy = sc.getScrollY(); childH = c.getHeight(); vpH = sc.getHeight(); }
  System.out.println("SCROLL y=" + sy + " max=" + max + " content=" + childH + " viewport=" + vpH);
  int[] loc = new int[2]; int[] sloc = new int[2]; if (sc != null) sc.getLocationOnScreen(sloc);
  for (View v : all) if (v instanceof TextView) { TextView t = (TextView) v; CharSequence cs = t.getText(); if (cs == null || cs.length() == 0) continue;
   t.getLocationOnScreen(loc);
   int top = loc[1], bottom = top + t.getHeight();
   boolean inList = sc != null && bottom > sloc[1] && top < sloc[1] + sc.getHeight();
   if (inList) System.out.println("VISIBLE top=" + (top - sloc[1]) + " h=" + t.getHeight() + " txt=[" + cs.toString().replace("\n", " / ").substring(0, Math.min(48, cs.length())) + "]"); }
  Assert.assertEquals("the list must sit on the newest answer after the window shrinks", max, sy);
  Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); root.draw(new Canvas(b));
  try (FileOutputStream o = new FileOutputStream(OUT + "/chat-keyboard-360.png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
 }
}
