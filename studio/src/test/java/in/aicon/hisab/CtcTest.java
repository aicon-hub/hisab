/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import in.aicon.hisab.ocr.Ctc;
import org.junit.Test;
import static org.junit.Assert.*;

/** The recogniser's decoder: blank, repeats and the character table. */
public class CtcTest {
 private static final String[] TABLE = {"", "a", "b", " ", "1"};

 private static float[] row(int n, int hot) { float[] r = new float[n]; r[hot] = 0.9f; return r; }

 @Test public void dropsBlanksAndRepeats() {
  float[][] logits = {row(5, 0), row(5, 1), row(5, 1), row(5, 2), row(5, 0), row(5, 3)};
  assertEquals("ab ", Ctc.decode(logits, TABLE).text);
 }

 @Test public void readsDigitsAndSpaces() {
  float[][] logits = {row(5, 4), row(5, 4), row(5, 0), row(5, 4), row(5, 3), row(5, 1)};
  assertEquals("11 a", Ctc.decode(logits, TABLE).text);
 }

 @Test public void allBlankGivesNothing() {
  float[][] logits = {row(5, 0), row(5, 0)};
  assertEquals("", Ctc.decode(logits, TABLE).text);
  assertEquals(0f, Ctc.decode(logits, TABLE).conf, 0.001f);
 }

 @Test public void confidenceIsTheMeanOfTheCharactersKept() {
  float[] a = new float[5]; a[1] = 0.8f;
  float[] b = new float[5]; b[2] = 0.4f;
  assertEquals(0.6f, Ctc.decode(new float[][]{a, b}, TABLE).conf, 0.001f);
 }
}
