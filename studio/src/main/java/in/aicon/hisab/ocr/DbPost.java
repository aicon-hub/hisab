/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab.ocr;

import java.util.ArrayList;
import java.util.List;

/**
 * DBNet post-processing without OpenCV: threshold the probability map, group the lit pixels into
 * connected regions, keep the ones that look like text lines, and grow each box by the unclip ratio.
 * Pure Java so it is unit-tested on the desktop.
 */
public final class DbPost {
 private DbPost() {}

 public static final class Box {
  public final int x0, y0, x1, y1; public final float score;
  Box(int x0, int y0, int x1, int y1, float score) { this.x0 = x0; this.y0 = y0; this.x1 = x1; this.y1 = y1; this.score = score; }
  public int width() { return x1 - x0; }
  public int height() { return y1 - y0; }
 }

 /** Regions smaller than this many lit pixels are noise, not text. */
 static final int MIN_PIXELS = 6;
 /** A line thinner than this in pixels is a smudge. */
 static final int MIN_SIDE = 3;

 /**
  * @param prob       probability map, row-major, values 0..1
  * @param thresh     pixel threshold (PP-OCRv6 small ships 0.2)
  * @param boxThresh  mean-score threshold for a region (ships 0.45)
  * @param unclip     how far to grow each box (ships 1.4)
  */
 public static List<Box> boxes(float[] prob, int w, int h, float thresh, float boxThresh, float unclip) {
  List<Box> out = new ArrayList<>();
  boolean[] lit = new boolean[w * h];
  for (int i = 0; i < lit.length; i++) lit[i] = prob[i] > thresh;
  boolean[] seen = new boolean[w * h];
  int[] stack = new int[Math.max(64, w * h / 8)];
  int[] pixels = new int[1 << 16];
  for (int start = 0; start < lit.length; start++) {
   if (!lit[start] || seen[start]) continue;
   int top = 0, count = 0;
   stack[top++] = start; seen[start] = true;
   int minX = w, minY = h, maxX = -1, maxY = -1;
   while (top > 0) {
    int p = stack[--top];
    if (count == pixels.length) { int[] bigger = new int[pixels.length * 2]; System.arraycopy(pixels, 0, bigger, 0, count); pixels = bigger; }
    pixels[count++] = p;
    int x = p % w, y = p / w;
    if (x < minX) minX = x; if (x > maxX) maxX = x;
    if (y < minY) minY = y; if (y > maxY) maxY = y;
    if (x > 0) { int q = p - 1; if (lit[q] && !seen[q]) { seen[q] = true; if (top == stack.length) { int[] bigger = new int[stack.length * 2]; System.arraycopy(stack, 0, bigger, 0, top); stack = bigger; } stack[top++] = q; } }
    if (x + 1 < w) { int q = p + 1; if (lit[q] && !seen[q]) { seen[q] = true; if (top == stack.length) { int[] bigger = new int[stack.length * 2]; System.arraycopy(stack, 0, bigger, 0, top); stack = bigger; } stack[top++] = q; } }
    if (y > 0) { int q = p - w; if (lit[q] && !seen[q]) { seen[q] = true; if (top == stack.length) { int[] bigger = new int[stack.length * 2]; System.arraycopy(stack, 0, bigger, 0, top); stack = bigger; } stack[top++] = q; } }
    if (y + 1 < h) { int q = p + w; if (lit[q] && !seen[q]) { seen[q] = true; if (top == stack.length) { int[] bigger = new int[stack.length * 2]; System.arraycopy(stack, 0, bigger, 0, top); stack = bigger; } stack[top++] = q; } }
   }
   if (count < MIN_PIXELS) continue;
   if (maxX - minX + 1 < MIN_SIDE || maxY - minY + 1 < MIN_SIDE) continue;
   float sum = 0; int n = 0;
   for (int i = 0; i < count; i++) { sum += prob[pixels[i]]; n++; }
   float score = n == 0 ? 0 : sum / n;
   if (score < boxThresh) continue;
   // Unclip: push the border out by area * ratio / perimeter, the way PaddleOCR does it.
   float bw = maxX - minX + 1, bh = maxY - minY + 1;
   float d = (bw * bh) * unclip / (2f * (bw + bh));
   int x0 = Math.max(0, Math.round(minX - d)), y0 = Math.max(0, Math.round(minY - d));
   int x1 = Math.min(w - 1, Math.round(maxX + d)), y1 = Math.min(h - 1, Math.round(maxY + d));
   if (x1 - x0 < MIN_SIDE || y1 - y0 < MIN_SIDE) continue;
   out.add(new Box(x0, y0, x1, y1, score));
  }
  return out;
 }
}
