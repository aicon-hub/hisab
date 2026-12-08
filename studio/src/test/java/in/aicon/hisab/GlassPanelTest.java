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

 @Test public void topEdgeCarriesAHotHairline() {
  Ui.density = 3f; Ui.dark = true; Ui.surface = 0xFF17181D; Ui.line = 0xFF282B33;
  Bitmap b = render(Glass.panel(24), 0xFF000000, 300, 140);
  float edge = lumAt(b, 150, 17), body = lumAt(b, 150, 90);
  assertTrue("top edge catches light: " + edge + " vs " + body, edge > body);
 }
}
