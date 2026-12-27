/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.widget.LinearLayout;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** 1.0.58: real frosted glass - tier choice, software blur math, live snapshot, dock and card wiring. */
@RunWith(RobolectricTestRunner.class) @Config(sdk = 35)
public class FrostTest {

 // ----- which phone gets which frost -----

 @Test public void tierChoosesLensOn13Plus() {
  assertEquals(Frost.TIER_LENS, Frost.tier(35, false, true));
  assertEquals(Frost.TIER_LENS, Frost.tier(33, false, true));
 }

 @Test public void tierFallsBackByPhone() {
  assertEquals(Frost.TIER_EFFECT, Frost.tier(31, false, true));
  assertEquals(Frost.TIER_SOFT, Frost.tier(30, false, true));
  assertEquals(Frost.TIER_SOFT, Frost.tier(26, false, true));
  assertEquals(Frost.TIER_OFF, Frost.tier(35, true, true));
  assertEquals(Frost.TIER_OFF, Frost.tier(35, false, false));
 }

 // ----- software blur math (the 8-11 path) -----

 @Test public void stackBlurLeavesUniformFieldUntouched() {
  int[] px = new int[64]; java.util.Arrays.fill(px, 0xFF336699);
  Frost.stackBlur(px, 8, 8, 3);
  for (int c : px) assertEquals(0xFF336699, c);
 }

 @Test public void stackBlurSmoothsASharpEdge() {
  int w = 16, h = 4; int[] px = new int[w * h];
  for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = x < w / 2 ? 0xFF000000 : 0xFFFFFFFF;
  Frost.stackBlur(px, w, h, 2);
  int grey = px[w + w / 2] & 255; // the first white column before the blur
  assertTrue("edge pixel must blur towards black, was " + grey, grey < 250);
  assertTrue("edge pixel must not crush to black, was " + grey, grey > 5);
 }

 @Test public void stackBlurRadiusZeroIsNoop() {
  int[] px = {0xFF000000, 0xFFFFFFFF}; int[] copy = px.clone();
  Frost.stackBlur(px, 2, 1, 0);
  assertArrayEquals(copy, px);
 }

 // ----- the glass must let the backdrop through -----

 @Test public void glassFillsStayTranslucent() {
  assertTrue("glass fill top must be translucent, was " + Integer.toHexString(Glass.glassFillTop()), (Glass.glassFillTop() >>> 24) < 0x90);
  assertTrue("glass fill bottom must be translucent", (Glass.glassFillBottom() >>> 24) < 0x90);
 }

 // ----- the snapshot really shows what is behind -----

 @Test public void snapshotCapturesWhatsBehind() throws Exception {
  MainActivity a = ShotTest.start(false);
  LinearLayout v = new LinearLayout(a); v.setBackgroundColor(0xFFFF0000);
  v.layout(0, 0, 200, 100);
  Bitmap s = Frost.snapshot(v, new Rect(0, 0, 200, 100), 4);
  assertEquals(50, s.getWidth()); assertEquals(25, s.getHeight());
  int c = s.getPixel(25, 12);
  assertTrue("snapshot must show the content behind, was " + Integer.toHexString(c), ((c >> 16) & 255) > 200 && (c & 255) < 60);
 }

 // ----- wiring -----

 @Test public void dockIsFrostedOnCapablePhones() throws Exception {
  MainActivity a = ShotTest.startGlass(false);
  assertTrue(a.dock instanceof android.widget.FrameLayout);
  assertNotNull("dock gets a frost view on a capable phone", a.dockFrost);
 }

 @Test public void cardsAreFlatAndRaised() throws Exception {
  MainActivity a = ShotTest.start(false);
  LinearLayout card = Ui.card(a);
  assertTrue("cards sit above the page", card.getElevation() > 0f);
  assertTrue("cards use the flat surface from 1.0.63, not a smoked panel", card.getBackground() instanceof android.graphics.drawable.GradientDrawable);
 }

 @Test public void frostViewNeverThrowsWhenTheShaderDrawFails() throws Exception {
  MainActivity a = ShotTest.startGlass(false);
  assertNotNull(a.dockFrost);
  a.dockFrost.setSnapshot(Frost.snapshot(a.tabHost, new Rect(0, 0, 200, 60), 4));
  Bitmap out = Bitmap.createBitmap(200, 60, Bitmap.Config.ARGB_8888);
  android.graphics.Canvas cv = new android.graphics.Canvas(out);
  a.dockFrost.layout(0, 0, 200, 60);
  a.dockFrost.draw(cv); // Robolectric software rendering rejects RuntimeShader; the plain-snapshot fallback must take over cleanly
  a.dockFrost.draw(cv);
 }
}
