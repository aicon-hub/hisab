/*
 * Hisab. Licensed under the GNU General Public License version 3 only (SPDX: GPL-3.0-only). See COPYING.md and LICENSE.
 */
package in.aicon.hisab;

import android.text.Spanned;
import android.text.style.StyleSpan;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w360dp-h780dp-notnight-xxhdpi")
public class ChatTextTest {
 static final String SAMPLE = " <think> Thinking Process:\n\n1. **Analyze the Request:** The user asks what the app can do.\n2. **Check the data:** totals follow.\n</think>\n\n**What Hisab can do**\n\n- Add an entry from a sentence, like `tea 20`\n- Show *where* your money went\n\n1. Entries\n2. Budgets";

 @Test public void reasoningNeverReachesTheAnswer() {
  String[] p = ChatText.split(SAMPLE);
  Assert.assertFalse(p[0].contains("Analyze the Request"));
  Assert.assertFalse(p[0].toLowerCase(java.util.Locale.ROOT).contains("thinking"));
  Assert.assertTrue(p[0].startsWith("**What Hisab can do**"));
  Assert.assertTrue(p[1].contains("Analyze the Request"));
 }
 @Test public void anEmptyThinkPairLeavesNothingBehind() {
  String[] p = ChatText.split(" <think></think>\n\nHello there");
  Assert.assertEquals("Hello there", p[0]);
  Assert.assertEquals("", p[1]);
 }
 @Test public void anUnclosedThinkBlockSwallowsOnlyTheReasoning() {
  String[] p = ChatText.split("Here is your answer. <think> still thinking");
  Assert.assertEquals("Here is your answer.", p[0]);
  Assert.assertTrue(p[1].contains("still thinking"));
 }
 @Test public void markdownBecomesSpansAndNoMarkersSurvive() {
  CharSequence out = ChatText.md(SAMPLE.split("</think>")[1], 0);
  String s = out.toString();
  Assert.assertFalse("raw asterisk: " + s, s.contains("*"));
  Assert.assertFalse("raw backtick: " + s, s.contains("`"));
  Assert.assertFalse("raw underscore marker: " + s, s.contains("_"));
  Assert.assertTrue(s.contains("• Add an entry"));
  Assert.assertTrue(s.contains("1. Entries"));
  Spanned sp = (Spanned) out;
  Assert.assertTrue(sp.getSpans(0, sp.length(), StyleSpan.class).length >= 2);
 }
 @Test public void fixedFactsAnswersIdentityAndCapabilityWithoutTheDataBlock() throws Exception {
  MainActivity a = ShotTest.start(false);
  Assert.assertTrue(FixedFacts.answer(a, "who is your creator").contains("Muhammed Salman"));
  Assert.assertNotNull(FixedFacts.answer(a, "what you can do in hisab apk"));
  Assert.assertNotNull(FixedFacts.answer(a, "hello"));
  Assert.assertNull(FixedFacts.answer(a, "how much did I spend on tea"));
  a.closeAll();
 }
}
