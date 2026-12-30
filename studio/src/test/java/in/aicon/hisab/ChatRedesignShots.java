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

/** Renders of the rebuilt Ask Hisab section: the empty page, a conversation, details open, and the settings sheet. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class ChatRedesignShots {
 static final String OUT = System.getProperty("shots", "/tmp/shots");

 static void snap(View v, String name) throws Exception {
  new File(OUT).mkdirs();
  int w = 1080, h = 2340;
  v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
  v.layout(0, 0, w, h);
  Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); v.draw(new Canvas(b));
  try (FileOutputStream o = new FileOutputStream(OUT + "/" + name + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
 }

 static void idle() { try { org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle(); } catch (Throwable t) { } }

 static void talk() {
  ChatPage.LOG.clear();
  ChatPage.LOG.add(new String[]{"me", "how much did I spend on food this month", ""});
  ChatPage.LOG.add(new String[]{"hisab", "**Food, this month**\n\nYou spent 3,540 on food across 12 entries.\n\n- Groceries took 2,110\n- Eating out took 1,430\n\nThat is 260 a day.", "AI model with your Hisab data. Qwen3.5 2B Instruct: 350 pieces, 5.6 per second.", "and on travel?"});
 }

 @Test public void empty() throws Exception {
  ChatPage.LOG.clear();
  MainActivity a = ShotTest.start(false);
  ChatPage.open(a); idle();
  snap(a.getWindow().getDecorView(), "chat-new-empty-360");
 }

 @Test public void conversation() throws Exception {
  talk();
  MainActivity a = ShotTest.start(false);
  ChatPage.open(a); idle();
  snap(a.getWindow().getDecorView(), "chat-new-talk-360");
 }

 @Test public void details() throws Exception {
  talk();
  MainActivity a = ShotTest.start(false);
  ChatPage.open(a); idle();
  java.util.List<View> all = new java.util.ArrayList<>(); collect(a.getWindow().getDecorView(), all);
  for (View v : all) if (v instanceof TextView && L.t("Show details").contentEquals(((TextView) v).getText())) { v.performClick(); break; }
  idle();
  snap(a.getWindow().getDecorView(), "chat-new-details-360");
 }

 @Test public void sheet() throws Exception {
  talk();
  MainActivity a = ShotTest.start(false);
  ChatPage.open(a); idle();
  ChatPage.more(a); idle();
  org.robolectric.shadows.ShadowLooper.idleMainLooper(500, java.util.concurrent.TimeUnit.MILLISECONDS);
  snap(a.getWindow().getDecorView(), "chat-new-sheet-360");
 }

 @Test public void homeBand() throws Exception {
  MainActivity a = ShotTest.start(false);
  View sv = a.tabHost.getChildAt(0);
  if (sv instanceof ScrollView) ((ScrollView) sv).scrollTo(0, 900);
  snap(a.getWindow().getDecorView(), "chat-new-home-band-360");
 }

 @Test public void models() throws Exception {
  MainActivity a = ShotTest.start(false);
  ModelsPage.open(a); idle();
  snap(a.getWindow().getDecorView(), "chat-new-models-360");
 }

 static void collect(View v, java.util.List<View> out) { out.add(v); if (v instanceof ViewGroup) { ViewGroup g = (ViewGroup) v; for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out); } }
}
