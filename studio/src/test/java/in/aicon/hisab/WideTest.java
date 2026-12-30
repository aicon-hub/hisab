/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;

/**
 * The two widths he checks by hand: 360dp (the small phone) and 430dp (the big one).
 * xxhdpi is 3x, so 1080px is 360dp and 1290px is 430dp. Every screen here also asserts that no
 * laid-out view spills past the edge of the box that holds it, which is what a clipped pill or a
 * squeezed header looks like before it becomes a picture.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w430dp-h900dp-notnight-xxhdpi")
public class WideTest {
 static final String OUT = System.getProperty("shots", "/tmp/shots");
 static final int W360 = 1080, W430 = 1290, H = 2340;

 static void snap(View v, int w, String name) throws Exception {
  new File(OUT).mkdirs();
  v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(H, View.MeasureSpec.EXACTLY));
  v.layout(0, 0, w, H);
  Bitmap b = Bitmap.createBitmap(w, H, Bitmap.Config.ARGB_8888); v.draw(new Canvas(b));
  try (FileOutputStream o = new FileOutputStream(OUT + "/" + name + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
 }

 static void idle() { try { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); } catch (Throwable t) { } }

 /** A view that sits past the right or left edge of its parent, or below a parent that does not scroll. */
 static String spill(View v, int w) {
  ViewParent pp = v.getParent();
  if (!(pp instanceof ViewGroup)) return null;
  ViewGroup p = (ViewGroup) pp;
  boolean scrolls = p instanceof ScrollView || p instanceof android.widget.HorizontalScrollView;
  for (int i = 0; i < p.getChildCount(); i++) {
   View c = p.getChildAt(i);
   if (c.getVisibility() != View.VISIBLE || c.getWidth() == 0) continue;
   String n = c.getClass().getSimpleName() + (c instanceof TextView ? "[" + ((TextView) c).getText() + "]" : "") + "#" + c.getId();
   if (c.getLeft() < -1) return n + " starts at " + c.getLeft() + " inside " + p.getClass().getSimpleName() + " of " + p.getWidth();
   if (c.getRight() > p.getWidth() + 1) return n + " ends at " + c.getRight() + " inside " + p.getClass().getSimpleName() + " of " + p.getWidth();
   if (!scrolls && c.getBottom() > p.getHeight() + 1) return n + " ends at y " + c.getBottom() + " inside " + p.getClass().getSimpleName() + " of " + p.getHeight();
   String deeper = spill(c, w);
   if (deeper != null) return deeper;
  }
  return null;
 }

 static void fits(View root, int w, String what) {
  String bad = spill(root, w);
  if (bad != null) fail(what + " at " + (w / 3) + "dp: " + bad);
 }

 static void seedChat() {
  ChatPage.LOG.clear();
  ChatPage.LOG.add(new String[]{"me", "What can you do in Hisab?", ""});
  ChatPage.LOG.add(new String[]{"hisab", "Hisab keeps your money diary on this phone.\n\n- Add an entry from a sentence, like `tea 20`\n- See where the money went, month by month", "AI model with your Hisab data. Qwen3.5 2B Instruct: 350 pieces, 5.6 per second."});
 }

 static void chat(boolean dark, int w, String name) throws Exception {
  seedChat();
  MainActivity a = ShotTest.start(dark);
  ChatPage.open(a); idle();
  View root = a.getWindow().getDecorView();
  snap(root, w, name);
  fits(root, w, "chat " + name);
 }

 static void home(boolean dark, int w, String name) throws Exception {
  MainActivity a = ShotTest.start(dark);
  View root = a.getWindow().getDecorView();
  snap(root, w, name);
  fits(root, w, "home " + name);
 }

 /** The rest of the page: the Coming up header, the Accounts header with its eye, the budget rings and the chart card. */
 static void homeLower(boolean dark, int w, String name, int y) throws Exception {
  MainActivity a = ShotTest.start(dark);
  View root = a.getWindow().getDecorView();
  snap(root, w, name + "-top");
  fits(root, w, "home " + name + " top");
  View sv = a.tabHost.getChildAt(0);
  if (sv instanceof ScrollView) { ((ScrollView) sv).scrollTo(0, y); snap(root, w, name); fits(root, w, "home " + name); }
 }

 @Test public void chat360() throws Exception { chat(false, W360, "wide-chat-360"); }
 @Test public void chat430() throws Exception { chat(false, W430, "wide-chat-430"); }
 @Test public void chat430Dark() throws Exception { chat(true, W430, "wide-chat-430-dark"); }
 @Test public void home360() throws Exception { home(false, W360, "wide-home-360"); }
 @Test public void home430() throws Exception { home(false, W430, "wide-home-430"); }
 @Test public void home430Dark() throws Exception { home(true, W430, "wide-home-430-dark"); }
 @Test public void home360Lower() throws Exception { homeLower(false, W360, "wide-home-360-lower", 1500); }
 @Test public void home430Lower() throws Exception { homeLower(false, W430, "wide-home-430-lower", 1500); }
 @Test public void home430Lower2() throws Exception { homeLower(false, W430, "wide-home-430-lower2", 2600); }
}
