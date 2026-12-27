/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import in.aicon.hisab.ocr.DbPost;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

/** The detector's post-processing, tested without a phone or a model. */
public class DbPostTest {
 private static float[] canvas(int w, int h) { return new float[w * h]; }
 private static void fill(float[] m, int w, int x0, int y0, int x1, int y1, float v) {
  for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) m[y * w + x] = v;
 }

 @Test public void findsTwoSeparateLines() {
  int w = 200, h = 100; float[] m = canvas(w, h);
  fill(m, w, 10, 10, 120, 26, 0.9f);
  fill(m, w, 10, 50, 90, 66, 0.9f);
  List<DbPost.Box> boxes = DbPost.boxes(m, w, h, 0.2f, 0.45f, 1.4f);
  assertEquals(2, boxes.size());
  assertTrue("first line starts at the left edge after unclip", boxes.get(0).x0 <= 10);
  assertTrue("first line still above the second", boxes.get(0).y1 < boxes.get(1).y0 + 6);
  assertTrue("second line is lower", boxes.get(1).y0 > boxes.get(0).y0);
 }

 @Test public void unclipGrowsTheBoxOutwards() {
  int w = 200, h = 100; float[] m = canvas(w, h);
  fill(m, w, 50, 40, 150, 60, 0.9f);
  List<DbPost.Box> boxes = DbPost.boxes(m, w, h, 0.2f, 0.45f, 1.4f);
  assertEquals(1, boxes.size());
  DbPost.Box b = boxes.get(0);
  assertTrue("left grows out", b.x0 < 50);
  assertTrue("right grows out", b.x1 > 150);
  assertTrue("top grows out", b.y0 < 40);
  assertTrue("bottom grows out", b.y1 > 60);
  assertTrue("stays inside the picture", b.x0 >= 0 && b.y0 >= 0 && b.x1 < w && b.y1 < h);
 }

 @Test public void dropsNoiseAndFaintRegions() {
  int w = 200, h = 100; float[] m = canvas(w, h);
  m[10 * w + 10] = 0.9f;                      // one pixel
  fill(m, w, 60, 40, 90, 60, 0.25f);          // above the pixel threshold, below the box score
  List<DbPost.Box> boxes = DbPost.boxes(m, w, h, 0.2f, 0.45f, 1.4f);
  assertEquals(0, boxes.size());
 }

 @Test public void keepsTextThatIsOnlyJustAboveThePixelThreshold() {
  int w = 100, h = 60; float[] m = canvas(w, h);
  fill(m, w, 10, 10, 60, 30, 0.5f);
  assertEquals(1, DbPost.boxes(m, w, h, 0.2f, 0.45f, 1.4f).size());
  assertEquals(0, DbPost.boxes(m, w, h, 0.6f, 0.45f, 1.4f).size());
 }
}
