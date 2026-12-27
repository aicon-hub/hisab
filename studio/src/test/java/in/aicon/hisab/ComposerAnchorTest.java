/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** The composer stays against the keyboard: with the IME open it sits at the bottom of what is left, never at the top. */
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class ComposerAnchorTest {
 static final String OUT = System.getProperty("shots", "/tmp/shots");
 MainActivity a;
 @Before public void start() throws Exception { a = ShotTest.start(false); ChatPage.LOG.clear(); }
 @After public void stop() { AiEngine.backend = AiEngine.JNI; AiEngine.loadedId = ""; }

 /** A model on the phone, and a chat that already has history: the case he hits. */
 static void ready(MainActivity a) throws Exception {
  AiEngine.backend = new ModelChatTest.Fake();
  AiModels.M m = ModelChat.floor();
  File f = AiModels.file(a, m); f.getParentFile().mkdirs(); f.createNewFile(); AiModels.mark(a, m);
  a.db.setPref("aiModel", m.id);
  for (int i = 0; i < 12; i++) ChatPage.LOG.add(new String[]{"me", "an earlier question " + i, ""});
 }

 static void layout(MainActivity a) { layout(a, 2340); }

 static void layout(MainActivity a, int h) {
  View root = a.getWindow().getDecorView();
  for (int i = 0; i < 2; i++) {
   root.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
   root.layout(0, 0, 1080, h);
   org.robolectric.shadows.ShadowLooper.idleMainLooper();
  }
 }

 /** The keyboard opens: the app is told the IME inset, exactly as the window does on a phone. */
 static void ime(MainActivity a, int px) { a.lastIme = px; a.updateInsets(a.topInset, a.bottomInset, px); }

 /** The layer's panel: the view that carries the page's size and place. */
 static View panel(MainActivity a, View in) {
  View p = in;
  while (p.getParent() != null && p.getParent() != a.layerHost) p = (View) p.getParent();
  if (p.getParent() == a.layerHost && p instanceof ViewGroup) return ((ViewGroup) p).getChildAt(1);
  return p;
 }

 static int y(View v) { int[] loc = new int[2]; v.getLocationInWindow(loc); return loc[1]; }

 /** Where the composer sits relative to the top of the keyboard. */
 static void assertOnTheKeyboard(View in, int keyboardTop) {
  int top = y(in), bottom = top + in.getHeight();
  assertTrue("composer must not be pushed up into the page, its top was at " + top + " with the keyboard at " + keyboardTop,
   top > keyboardTop - 400);
  assertTrue("composer must not hang below the keyboard, its bottom was at " + bottom + " with the keyboard at " + keyboardTop,
   bottom <= keyboardTop + 24);
 }

 @Test public void theComposerSitsAgainstTheKeyboard() throws Exception {
  ready(a); ChatPage.open(a); layout(a);
  View in = a.root.findViewWithTag("chatInput");
  assertNotNull(in);
  ime(a, 900); layout(a);
  assertOnTheKeyboard(in, 2340 - 900);
 }

 /** Some phones also resize the window for the keyboard, so the inset and the resize both apply. */
 @Test public void aWindowThatAlsoShrinksDoesNotPushItToTheTop() throws Exception {
  ready(a); ChatPage.open(a); layout(a);
  ime(a, 900); layout(a, 1440);
  assertTrue("composer must stay in the lower half, was at " + y(a.root.findViewWithTag("chatInput")), y(a.root.findViewWithTag("chatInput")) > 1440 / 2);
 }

 /** The set-up strip above the messages grows when a model arrives. It must never take the composer's room. */
 @Test public void aTallStripDoesNotLiftTheComposer() throws Exception {
  ready(a); ChatPage.open(a); layout(a);
  View strip = a.root.findViewWithTag("chatTop");
  assertNotNull("the strip must be findable", strip);
  View spacer = new View(a); ((LinearLayout) strip).addView(spacer, new LinearLayout.LayoutParams(-1, 1200));
  layout(a);
  ime(a, 900); layout(a);
  assertOnTheKeyboard(a.root.findViewWithTag("chatInput"), 2340 - 900);
 }

 /** If the keyboard interrupts the page's open animation the page is left squashed near the top; opening it must put it back. */
 @Test public void aCutShortOpenAnimationIsPutBackWhenTheKeyboardOpens() throws Exception {
  ready(a); ChatPage.open(a); layout(a);
  View in = a.root.findViewWithTag("chatInput");
  View pn = panel(a, in);
  pn.setPivotY(2340 / 2f); pn.setScaleY(0.06f); pn.setTranslationY(-2340 / 2f); layout(a);
  assertTrue("a squashed page is what puts the composer at the top, it was at " + y(in), y(in) < 2340 / 4);
  ime(a, 900); layout(a);
  assertEquals("the page must be back at its resting size", 1f, pn.getScaleY(), 0.001f);
  assertEquals("the page must be back at its resting place", 0f, pn.getTranslationY(), 0.001f);
  assertOnTheKeyboard(in, 2340 - 900);
 }

 /** Typing with a model loaded and a long chat behind him: the composer stays put and the newest answer stays reachable. */
 @Test public void typingWithAModelLoadedAndALongChatDoesNotMoveIt() throws Exception {
  ready(a); ChatPage.open(a); layout(a);
  View in = a.root.findViewWithTag("chatInput");
  ime(a, 900); layout(a);
  int before = y(in);
  ((android.widget.EditText) in).setText("tea 20");
  ChatPage.LOG.add(new String[]{"hisab", ChatShotTest.ANSWER, ChatShotTest.NOTE});
  ChatPage.refresh(a); layout(a);
  assertEquals("the composer must not move while he types or while an answer lands", before, y(in));
  assertOnTheKeyboard(in, 2340 - 900);
 }

 /** The pixels, for a look with his eyes: model loaded, long chat, keyboard up. */
 @Test public void shotWithTheKeyboardUp() throws Exception {
  new File(OUT).mkdirs();
  ready(a); ChatPage.open(a); layout(a);
  ChatPage.LOG.add(new String[]{"hisab", ChatShotTest.ANSWER, ChatShotTest.NOTE});
  ChatPage.refresh(a); ime(a, 900); layout(a);
  View decor = a.getWindow().getDecorView();
  int w = decor.getWidth(), h = decor.getHeight();
  float s = 360f / w;
  Bitmap b = Bitmap.createBitmap(360, Math.round(h * s), Bitmap.Config.ARGB_8888);
  Canvas c = new Canvas(b); c.scale(s, s);
  decor.draw(c);
  /* Where the keyboard sits, so the picture shows what "against the keyboard" means. */
  android.graphics.Paint p = new android.graphics.Paint(); p.setColor(0x33000000);
  int kbTop = h - a.keyboardInset;
  c.drawRect(0, kbTop, w, h, p);
  p.setColor(0xFF888888); p.setTextSize(34);
  c.drawText("keyboard starts here", 24, kbTop - 16, p);
  try (FileOutputStream o = new FileOutputStream(OUT + "/composer-keyboard-360.png")) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
  View in2 = a.root.findViewWithTag("chatInput");
  System.out.println("SHOT composerY=" + y(in2) + " bottom=" + (y(in2) + in2.getHeight()) + " kbTop=" + kbTop + " imgH=" + b.getHeight());
  assertTrue("the composer must be drawn above the keyboard line", y(in2) + in2.getHeight() <= kbTop + 24);
  assertTrue(new File(OUT + "/composer-keyboard-360.png").length() > 2000);
 }
}
