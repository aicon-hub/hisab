/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.io.InputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** The ported tokenizer must agree with the one the weights were trained with, exactly. */
@RunWith(RobolectricTestRunner.class)
public class TinyBpeTest {
 private TinyBpe open() throws Exception {
  try (InputStream in = org.robolectric.RuntimeEnvironment.getApplication().getAssets().open("tiny/tok.bin")) { return TinyBpe.load(in); }
 }

 @Test public void englishTokenisesTheWayTheModelWasTrained() throws Exception {
  TinyBpe bpe = open();
  assertEquals("[7890, 413, 655, 2930]", java.util.Arrays.toString(bpe.encode("what is my balance")));
  assertEquals("[20112]", java.util.Arrays.toString(bpe.encode("balance")));
  assertEquals("[500, 2274, 221, 59, 17060, 52, 61, 774, 8892, 14]", java.util.Arrays.toString(bpe.encode("You spent [AMT] this month.")));
  assertEquals("[9538, 430]", java.util.Arrays.toString(bpe.encode("don't")));
 }

 @Test public void thePromptTemplateTokenisesTheSameWay() throws Exception {
  TinyBpe bpe = open();
  assertEquals("[49, 26, 552, 413, 655, 2930, 199, 38, 26, 2930, 199, 33, 26, 221]",
   java.util.Arrays.toString(bpe.encode("Q: what is my balance\nF: balance\nA: ")));
 }

 @Test public void malayalamFallsBackToBytesRatherThanFailing() throws Exception {
  TinyBpe bpe = open();
  int[] ids = bpe.encode("ഈ മാസം എത്ര ചെലവായി");
  assertTrue("Malayalam must tokenise, even if only as bytes", ids.length > 20);
  assertEquals("ഈ മാസം എത്ര ചെലവായി", bpe.decode(ids));
 }

 @Test public void everyStringComesBackUnchanged() throws Exception {
  TinyBpe bpe = open();
  String[] in = {"  leading and trailing  ", "tab\there", "I'LL", "1234567890", "!!!???", "mixed മലയാളം and English", "line\nbreak", "UPPER lower MiXeD"};
  for (String s : in) assertEquals(s, bpe.decode(bpe.encode(s)));
 }
}
