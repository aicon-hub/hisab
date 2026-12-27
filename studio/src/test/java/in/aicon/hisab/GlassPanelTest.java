/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.*;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** 1.0.60: the glass panel itself - thickness shading, specular rim, accent glow. Pixel checks on a software canvas. */
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = 35)
public class GlassPanelTest {

 static Bitmap render(android.graphics.drawable.Drawable d, int bg, int w, int h) {
  Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
  b.eraseColor(bg);
  d.setBounds(16, 16, w - 16, h - 16);
  d.draw(new Canvas(b));
  return b;
 }

 static float lumAt(Bitmap b, int x, int y) {
  int c = b.getPixel(x, y);
  return (0.299f * ((c >> 16) & 0xFF) + 0.587f * ((c >> 8) & 0xFF) + 0.114f * (c & 0xFF)) / 255f;
 }

 static void resetSampling() {
  Glass.pageSnap = null; Glass.pageSnapBlur = null; Glass.pageDown = 4; Glass.pageOx = Glass.pageOy = 0;
  Glass.manualSimple = false; Glass.degradedAuto = false; Glass.ui = true; Glass.sampleFails = 0; Glass.lastSnapSum = -1; Glass.snapAt = 0;
  Glass.capturing = false;
 }

 @Test public void watchdogDegradesAfterRepeatedFailures() {
  resetSampling();
  org.junit.Assert.assertTrue(Glass.samplingOn());
  Glass.noteSampleFail("t", new RuntimeException("x"));
  Glass.noteSampleOk();
  org.junit.Assert.assertEquals(0, Glass.sampleFails);
  Glass.noteSampleFail("t", new RuntimeException("x")); Glass.noteSampleFail("t", new RuntimeException("x"));
  org.junit.Assert.assertTrue(Glass.samplingOn());
  Glass.noteSampleFail("t", new RuntimeException("x"));
  org.junit.Assert.assertFalse("3 failures drop to simple", Glass.samplingOn());
  org.junit.Assert.assertTrue(Glass.degradedAuto);
  Glass.setManualSimple(false);
  org.junit.Assert.assertTrue(Glass.samplingOn());
  Glass.setManualSimple(true);
  org.junit.Assert.assertFalse(Glass.samplingOn());
 }

 @Test public void unchangedSnapshotDoesNotRepaint() {
  resetSampling();
  Bitmap b = Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888); b.eraseColor(0xFF336699);
  long s1 = Glass.snapSum(b);
  org.junit.Assert.assertTrue("first sum repaints", Glass.shouldRepaint(s1));
  org.junit.Assert.assertFalse("same page again: no repaint", Glass.shouldRepaint(s1));
  for (int y = 10; y < 16; y++) for (int x = 0; x < 40; x++) b.setPixel(x, y, 0xFFFF0000); // a small content change, like scrolling text
  long s2 = Glass.snapSum(b);
  org.junit.Assert.assertTrue("a small content change is seen", s1 != s2);
  org.junit.Assert.assertTrue("changed page repaints", Glass.shouldRepaint(s2));
 }

 @Test public void staleOrSimpleMeansNotLive() {
  resetSampling();
  Glass.pageSnap = Bitmap.createBitmap(10, 10, Bitmap.Config.ARGB_8888);
  Glass.snapAt = android.os.SystemClock.uptimeMillis();
  org.junit.Assert.assertTrue(Glass.liveNow());
  Glass.snapAt -= 2000;
  org.junit.Assert.assertFalse("stale snapshot is not live", Glass.liveNow());
  Glass.snapAt = android.os.SystemClock.uptimeMillis();
  Glass.manualSimple = true;
  org.junit.Assert.assertFalse("manual simple is not live", Glass.liveNow());
  Glass.manualSimple = false; Glass.degradedAuto = true;
  org.junit.Assert.assertFalse("auto degraded is not live", Glass.liveNow());
 }

 @Test public void fringeBlendKeepsTheCentreBlurred() {
  resetSampling();
  Ui.density = 3f; Ui.dark = false; Ui.surface = 0xFFFFFFFF; Ui.line = 0xFFE3DDCF; Ui.bg = 0xFFF6F3EC;
  // half black, half white page; a fully blurred centre is mid grey in every channel
  Bitmap snap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888);
  snap.eraseColor(0xFF000000);
  for (int y = 0; y < 200; y++) for (int x = 100; x < 200; x++) snap.setPixel(x, y, 0xFFFFFFFF);
  int[] px = new int[200 * 200]; snap.getPixels(px, 0, 200, 0, 0, 200, 200); Frost.stackBlur(px, 200, 200, 12);
  Bitmap blur = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888); blur.setPixels(px, 0, 200, 0, 0, 200, 200);
  Glass.pageDown = 1; Glass.pageSnap = snap; Glass.pageSnapBlur = blur; Glass.snapAt = android.os.SystemClock.uptimeMillis();
  android.graphics.drawable.Drawable d = Glass.panel(20); d.setBounds(0, 0, 200, 200);
  if (d instanceof Glass.Panel) ((Glass.Panel) d).setPageOffset(0, 0);
  Bitmap out = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888); out.eraseColor(0xFFF6F3EC);
  d.draw(new Canvas(out));
  int cpx = out.getPixel(100, 100);
  int r = (cpx >> 16) & 0xFF, g = (cpx >> 8) & 0xFF, bl = cpx & 0xFF;
  int spread = Math.max(r, Math.max(g, bl)) - Math.min(r, Math.min(g, bl));
  org.junit.Assert.assertTrue("centre channels stay blurred together, spread " + spread + " (r " + r + " g " + g + " b " + bl + ")", spread < 30);
  org.junit.Assert.assertTrue("away from the rim the blur keeps the sides apart", Math.abs(lumAt(out, 40, 100) - lumAt(out, 160, 100)) > 0.25);
  Glass.pageDown = 4;
 }

 @Test public void panelHasThicknessTopBrighterThanBottom() {
  Ui.density = 3f; Ui.dark = false; Ui.surface = 0xFFFFFFFF; Ui.line = 0xFFE3DDCF;
  Bitmap b = render(Glass.panel(24), 0xFF202020, 300, 140);
  float top = lumAt(b, 150, 30), mid = lumAt(b, 150, 70), bot = lumAt(b, 150, 116);
  assertTrue("top brighter than mid: " + top + " vs " + mid, top > mid + 0.03f);
  assertTrue("mid brighter than bottom: " + mid + " vs " + bot, mid > bot + 0.03f);
 }

 @Test public void tintedPanelRimGlowsWithAccent() {
  Ui.density = 3f; Ui.dark = true; Ui.surface = 0xFF17181D; Ui.line = 0xFF282B33;
  Bitmap b = render(Glass.tinted(24, 0xFFC7F23A, true), 0xFF101010, 300, 140);
  int rim = b.getPixel(150, 123); // bottom rim: shaded accent
  int g = (rim >> 8) & 0xFF, bl = rim & 0xFF;
  assertTrue("bottom rim keeps the accent hue, g " + g + " b " + bl, g > bl);
  float top = lumAt(b, 150, 20), mid = lumAt(b, 150, 70);
  assertTrue("lit top brighter than body: " + top + " vs " + mid, top > mid);
 }

 @Test public void darkPanelIsTranslucent() {
  Ui.density = 3f; Ui.dark = true; Ui.surface = 0xFF17181D; Ui.line = 0xFF282B33;
  Bitmap b = render(Glass.panel(24), 0xFF804020, 300, 140);
  int center = b.getPixel(150, 70);
  assertTrue("backdrop shows through the smoke", center != 0xFF17181D && center != 0xFF804020);
 }

 @Test public void panelSamplesThePageBehindIt() {
  Ui.density = 3f; Ui.dark = false; Ui.surface = 0xFFFFFFFF; Ui.line = 0xFFE3DDCF;
  android.graphics.Bitmap snap = android.graphics.Bitmap.createBitmap(80, 40, Bitmap.Config.ARGB_8888);
  new Canvas(snap).drawColor(0xFFFF0000);
  Glass.pageSnap = snap; Glass.pageSnapBlur = snap; Glass.pageDown = 1; Glass.pageOx = 0; Glass.pageOy = 0;
  Glass.Panel p = (Glass.Panel) Glass.panel(24);
  p.setPageOffset(0, 0);
  Bitmap b = render(p, 0xFF00FF00, 60, 50); // panel covers snap x 16..44, all red
  int center = b.getPixel(30, 25);
  assertTrue("panel shows the red page behind, got " + Integer.toHexString(center), ((center >> 16) & 0xFF) > 0x90);
  p.setPageOffset(0, 0);
  android.graphics.Bitmap snap2 = android.graphics.Bitmap.createBitmap(80, 40, Bitmap.Config.ARGB_8888);
  new Canvas(snap2).drawColor(0xFF0000FF);
  Glass.pageSnap = snap2; Glass.pageSnapBlur = snap2;
  Bitmap b2 = render(p, 0xFF00FF00, 60, 50);
  int c2 = b2.getPixel(30, 25);
  assertTrue("panel follows the page colour, got " + Integer.toHexString(c2), (c2 & 0xFF) > 0x90);
  Glass.pageSnap = null; Glass.pageSnapBlur = null;
 }

 @Test public void topEdgeCarriesAHotHairline() {
  Ui.density = 3f; Ui.dark = true; Ui.surface = 0xFF17181D; Ui.line = 0xFF282B33;
  Bitmap b = render(Glass.panel(24), 0xFF000000, 300, 140);
  float edge = lumAt(b, 150, 17), body = lumAt(b, 150, 90);
  assertTrue("top edge catches light: " + edge + " vs " + body, edge > body);
 }

 @Test public void glassDrawsNothingWhileTheSnapshotIsTaken() {
  resetSampling();
  Ui.density = 3f; Ui.dark = false; Ui.surface = 0xFFFFFFFF;
  int bg = 0xFF00FF00;
  Glass.capturing = true;
  Bitmap shot;
  try { shot = render(Glass.panel(20), bg, 200, 120); } finally { Glass.capturing = false; }
  int diff = 0;
  for (int y = 0; y < 120; y += 4) for (int x = 0; x < 200; x += 4) if (shot.getPixel(x, y) != bg) diff++;
  org.junit.Assert.assertEquals("the page snapshot must not contain the glass itself", 0, diff);
  Bitmap after = render(Glass.panel(20), bg, 200, 120);
  org.junit.Assert.assertTrue("outside a capture the panel draws", after.getPixel(100, 60) != bg);
 }

 @Test public void rimBandKeepsTheFringeAtTheEdge() {
  resetSampling();
  Ui.density = 3f;
  float w = 600, h = 60, rad = 24, band = Glass.rimBand(w, h);
  org.junit.Assert.assertTrue("band is a few dp, capped by the short side: " + band, band > 1f && band <= Ui.dp(7f));
  org.junit.Assert.assertTrue("centre stays clean: " + Glass.rimNear(w / 2, h / 2, w, h, rad, band), Glass.rimNear(w / 2, h / 2, w, h, rad, band) < 0.05f);
  org.junit.Assert.assertTrue("rim is lit: " + Glass.rimNear(1, h / 2, w, h, rad, band), Glass.rimNear(1, h / 2, w, h, rad, band) > 0.85f);
  int onNew = 0, onOld = 0, tot = 0;
  for (int y = 0; y < h; y += 2) for (int x = 0; x < w; x += 2) {
   tot++;
   if (Glass.rimNear(x, y, w, h, rad, band) > 0.1f) onNew++;
   float cx = x / w - 0.5f, cy = y / h - 0.5f, d = (float) Math.hypot(cx, cy);
   float t = Math.max(0f, Math.min(1f, (d - 0.18f) / (0.55f - 0.18f)));
   if (t * t * (3 - 2 * t) > 0.1f) onOld++;
  }
  org.junit.Assert.assertTrue("the fringe covers far less of a wide bar than the centre-normalised mask did: new " + onNew + " old " + onOld, onNew * 2 < onOld);
 }

 @Test public void lensShadersMaskByDistanceFromTheRim() {
  org.junit.Assert.assertTrue("panel lens uses the rounded-rect distance field", Glass.Panel.PANEL_LENS.contains("- rad;"));
  org.junit.Assert.assertTrue("frost lens uses the rounded-rect distance field", Frost.LENS.contains("- rad;"));
  org.junit.Assert.assertFalse("panel lens dropped the centre-normalised mask", Glass.Panel.PANEL_LENS.contains("0.18, 0.55"));
  org.junit.Assert.assertFalse("frost lens dropped the centre-normalised mask", Frost.LENS.contains("0.18, 0.55"));
  org.junit.Assert.assertTrue(Glass.Panel.PANEL_LENS.contains("uniform float rim"));
  org.junit.Assert.assertTrue(Frost.LENS.contains("uniform float rim"));
 }
}
