/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab.ocr;

/**
 * Greedy CTC decode for the recogniser: take the best class at each step, drop repeats and the blank,
 * and read the rest off the character table. Pure Java so it is unit-tested on the desktop.
 */
public final class Ctc {
 private Ctc() {}

 public static final class Out {
  public final String text; public final float conf;
  Out(String text, float conf) { this.text = text; this.conf = conf; }
 }

 /**
  * @param logits rows of class scores, one row per time step
  * @param table  class names; table[0] is the blank and is never printed
  */
 public static Out decode(float[][] logits, String[] table) {
  StringBuilder s = new StringBuilder();
  double sum = 0; int n = 0; int prev = -1;
  for (float[] row : logits) {
   if (row == null || row.length == 0) continue;
   int best = 0; float top = row[0];
   for (int i = 1; i < row.length; i++) if (row[i] > top) { top = row[i]; best = i; }
   if (best != 0 && best != prev && best < table.length) { s.append(table[best]); sum += top; n++; }
   prev = best;
  }
  return new Out(s.toString(), n == 0 ? 0f : (float) (sum / n));
 }
}
